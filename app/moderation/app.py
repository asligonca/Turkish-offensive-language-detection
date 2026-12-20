"""Tweet moderasyon servisi — ELECTRA (dbmdz/electra-base-turkish-cased-discriminator, 5 sınıf).

Çalıştırma:
    cd moderation
    .venv/bin/uvicorn app:app --port 8000

Ortam değişkenleri:
    MODEL_DIR  : model klasörü (varsayılan model/)
    MAX_LEN    : token sınırı (eğitimle aynı: 128)
    DEVICE     : cpu | mps | cuda (varsayılan: otomatik)
"""
import json
import os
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


# --- API ---
app = FastAPI(title="Tweet Moderasyon")


class Istek(BaseModel):
    text: str = Field(..., max_length=2000)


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
