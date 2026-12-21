"""Tweet moderasyon servisi — ELECTRA (dbmdz/electra-base-turkish-cased-discriminator, 5 sınıf).

Çalıştırma:
    cd moderation
    .venv/bin/uvicorn app:app --port 8000

Ortam değişkenleri:
    MODEL_DIR  : model klasörü (varsayılan model/)
    MAX_LEN    : token sınırı (eğitimle aynı: 128)
    DEVICE     : cpu | mps | cuda (varsayılan: otomatik)
    EXPLAIN_MAX_EVALS : /explain için SHAP model çağrısı sınırı (varsayılan 500, Berkay'ın notebook'u 08 ile aynı)
"""
import json
import os
import threading
from pathlib import Path

import torch
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field
from transformers import AutoModelForSequenceClassification, AutoTokenizer

from onisleme import clean_text

BASE_DIR = Path(__file__).resolve().parent
MODEL_DIR = Path(os.getenv(
    "MODEL_DIR",
    BASE_DIR / "model",
))
MAX_LEN = int(os.getenv("MAX_LEN", "128"))

# --- Model ---
bilgi = json.loads((MODEL_DIR / "egitim_bilgisi.json").read_text(encoding="utf-8"))
SINIFLAR = bilgi["siniflar"]
HAKARET_DEGIL = set(bilgi["hakaret_degil"])
MODEL_SURUM = "electra_" + bilgi.get("agirlik_yontemi", "final")

# Not: torch dinamik int8 denendi; Apple Silicon CPU'da fp32'den ~17 kat yavaş ve API deprecated -> kullanılmıyor.
CIHAZ = os.getenv("DEVICE") or ("cuda" if torch.cuda.is_available() else ("mps" if torch.backends.mps.is_available() else "cpu"))
tokenizer = AutoTokenizer.from_pretrained(MODEL_DIR)
model = AutoModelForSequenceClassification.from_pretrained(MODEL_DIR).to(CIHAZ).eval()
assert [model.config.id2label[i] for i in range(len(SINIFLAR))] == SINIFLAR, "Model sınıf sırası farklı!"


def siniflandir(metinler):
    hazir = [clean_text(m) for m in metinler]
    with torch.no_grad():
        enc = tokenizer(hazir, truncation=True, max_length=MAX_LEN, padding=True, return_tensors="pt").to(CIHAZ)
        olas = torch.softmax(model(**enc).logits.float(), dim=-1).cpu()
    sonuc = []
    for satir in olas:
        i = int(satir.argmax())
        etiket = SINIFLAR[i]
        sonuc.append({
            "label": etiket,
            "score": round(float(satir[i]), 4),
            "offensive": etiket not in HAKARET_DEGIL,
            "probs": {c: round(float(p), 4) for c, p in zip(SINIFLAR, satir)},
            "model": MODEL_SURUM,
        })
    return sonuc


# --- Açıklama (SHAP) ---
# notebooks/08_shap_aciklanabilirlik.ipynb ile aynı yöntem: Partition explainer, metin maskeleyici,
# clean_text sonrası metin. Pahalı olduğu için yalnızca /explain ile, istek üzerine çalışır.
EXPLAIN_MAX_EVALS = int(os.getenv("EXPLAIN_MAX_EVALS", "500"))
_aciklayici = None
_aciklama_kilidi = threading.Lock()  # SHAP yüzlerce ileri geçiş yapar; aynı anda tek açıklama


def _olasiliklar(hazir_metinler):
    with torch.no_grad():
        enc = tokenizer(list(hazir_metinler), truncation=True, max_length=MAX_LEN, padding=True, return_tensors="pt").to(CIHAZ)
        return torch.softmax(model(**enc).logits.float(), dim=-1).cpu().numpy()


def _kelimelere_topla(parcalar, degerler):
    """Alt-kelime parçalarını boşluğa göre kelimelere birleştirir; SHAP değerleri toplanabilir."""
    # SHAP'ın Text maskeleyicisi boşluğu parçanın sonuna ekler ("ederim ", "şeref", "siz", "sin").
    kelimeler, yeni_kelime = [], True
    for parca, deger in zip(parcalar, degerler):
        if parca.strip():
            if yeni_kelime or not kelimeler:
                kelimeler.append({"word": parca.strip(), "value": deger})
            else:
                kelimeler[-1]["word"] += parca.strip()
                kelimeler[-1]["value"] += deger
        yeni_kelime = parca[-1:].isspace() if parca else yeni_kelime
    return [{"word": k["word"], "value": round(k["value"], 4)} for k in kelimeler]


def acikla(metin, sinif=None):
    global _aciklayici
    import shap  # ağır içe aktarma; /predict kullanan servis başlangıcını yavaşlatmasın

    hazir = clean_text(metin)
    olas = _olasiliklar([hazir])[0]
    tahmin = SINIFLAR[int(olas.argmax())]
    sinif = sinif or tahmin
    j = SINIFLAR.index(sinif)
    with _aciklama_kilidi:
        if _aciklayici is None:
            _aciklayici = shap.Explainer(_olasiliklar, shap.maskers.Text(tokenizer), output_names=SINIFLAR)
        sv = _aciklayici([hazir], max_evals=EXPLAIN_MAX_EVALS, silent=True)[0]
    parcalar = [str(x) for x in sv.data]
    degerler = [float(v) for v in sv.values[:, j]]
    return {
        "label": tahmin,
        "explained_label": sinif,
        "score": round(float(olas[j]), 4),
        "base_value": round(float(sv.base_values[j]), 4),
        "clean_text": hazir,
        "tokens": [{"token": p, "value": round(d, 4)} for p, d in zip(parcalar, degerler) if p.strip()],
        "words": _kelimelere_topla(parcalar, degerler),
        "model": MODEL_SURUM,
        "method": "shap_partition",
    }


# --- API ---
app = FastAPI(title="Tweet Moderasyon")


class Istek(BaseModel):
    text: str = Field(..., max_length=2000)


class AciklamaIstegi(BaseModel):
    text: str = Field(..., max_length=2000)
    label: str | None = None  # boşsa tahmin edilen sınıf açıklanır


class TopluIstek(BaseModel):
    texts: list[str] = Field(..., max_length=64)


@app.get("/health")
def health():
    return {"status": "ok", "model": MODEL_SURUM, "device": CIHAZ, "classes": SINIFLAR}


@app.post("/predict")
def predict(istek: Istek):
    if not istek.text.strip():
        raise HTTPException(400, "Metin boş")
    return siniflandir([istek.text])[0]


@app.post("/predict/batch")
def predict_batch(istek: TopluIstek):
    return siniflandir(istek.texts) if istek.texts else []


@app.post("/explain")
def explain(istek: AciklamaIstegi):
    if not istek.text.strip():
        raise HTTPException(400, "Metin boş")
    if istek.label is not None and istek.label not in SINIFLAR:
        raise HTTPException(400, f"Bilinmeyen sınıf: {istek.label}")
    return acikla(istek.text, istek.label)
