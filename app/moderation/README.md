# Moderasyon servisi (ELECTRA)

Tweet ve DM'leri 5 sınıfa ayırır: `yok`, `hedefsiz_kufur`, `tck125_sovme`, `tck106_tehdit`, `tck216_asagilama`.
Model: `model/` (`dbmdz/electra-base-turkish-cased-discriminator`, ağırlıksız, 3 epoch).
Kaynak: Drive'daki model klasörü. `model.safetensors` (~440 MB) git dışındadır, elle indirilip bu klasöre konur.
Test metrikleri: `sonuclar/ozet_electra.json` (17.255 satırlık kilitli test, macro-F1 0.759, ikili F1 0.895).

## Çalıştırma

```bash
cd moderation
python3 -m venv .venv
.venv/bin/pip install -r requirements.txt
.venv/bin/uvicorn app:app --port 8000
```

Sonra backend'i başlatın (bkz. [`app/SETUP.md`](../SETUP.md)). Bağlantı ayarları `backend/src/main/resources/application.properties` içindeki `moderation.*` anahtarlarındadır.
Servis kapalıysa tweet'ler yine yayınlanır, sınıfları boş kalır ve inceleme kuyruğuna girer.
Admin panelindeki "Sınıfsızları etiketle" düğmesi bu tweet'leri sonradan sınıflandırır.

## API

| Uç | Girdi | Çıktı |
|---|---|---|
| `GET /health` | – | model, cihaz, sınıflar |
| `POST /predict` | `{"text": "..."}` | `{"label", "score", "offensive", "probs", "model"}` |
| `POST /predict/batch` | `{"texts": [...]}` (en fazla 64) | yukarıdakinin listesi |
| `POST /explain` | `{"text": "...", "label": null}` | `{"label", "explained_label", "score", "base_value", "clean_text", "tokens", "words", "model", "method"}` |

`offensive`, eğitimdeki tanımı izler: yalnızca TCK maddeleri. `hedefsiz_kufur` offensive sayılmaz.

## Açıklama (SHAP)

`/explain`, Berkay'ın `notebooks/08_shap_aciklanabilirlik.ipynb` notebook'undaki yöntemi kullanır: Partition explainer, metin maskeleyici, `clean_text` sonrası metin, `max_evals` 500.
`label` boşsa tahmin edilen sınıf açıklanır. Belirli bir sınıfın açıklaması için `label` verilir (ör. `"yok"`).

- `tokens`: modelin alt-kelime parçaları ve SHAP değerleri (`şeref`, `siz`, `sin`).
- `words`: aynı değerlerin kelime başına toplamı. SHAP değerleri toplanabilir: `base_value + Σ value ≈ score`.
- Pozitif değer, kelimenin açıklanan sınıfın olasılığını artırdığını gösterir. Negatif değer olasılığı azaltır.

Bir açıklama yüzlerce model çağrısı yapar. Apple Silicon'da (MPS) tweet başına 8–10 sn, Colab CPU'da 14–72 sn sürdü.
Bu yüzden tweet gönderme akışında çağrılmaz, yalnızca istek üzerine çalışır. Aynı anda tek açıklama hesaplanır.
Süreyi kısaltmak için `EXPLAIN_MAX_EVALS` düşürülebilir. Değer düşerse açıklamanın kesinliği de düşer.

## Ön işleme

`onisleme.py`, eğitimdeki `clean_text` ile (Aslı'nın notebook'u, HÜCRE 5) birebir aynıdır.
2026-12-20'de eğitim verisindeki 56.956 metnin tamamında `clean_text` sütunuyla aynı çıktıyı verdiği doğrulandı.
Modeli yeniden eğitirseniz bu dosyayı da güncelleyin.

## Uygulamadaki karar politikası (`ModerationPolicy.java`)

| Sınıf | Davranış |
|---|---|
| `yok` | yayınla |
| `hedefsiz_kufur` | yayınla, akışta bulanık göster |
| `tck125_sovme` | "Yine de paylaşılsın mı?" uyarısı; onaylanırsa yayınla ve inceleme kuyruğuna al |
| `tck106_tehdit` | skor ≥ 0.85: admin onayına kadar gizle; altında: sövme gibi davran |
| `tck216_asagilama` | yayınla ve inceleme kuyruğuna al (sınıfın precision'ı 0.48, otomatik işlem yok) |
| skor < 0.53 | otomatik işlem yok; TCK etiketiyse yalnızca kuyruğa al |

Ek davranışlar:
- Yanıtlar: hakaretli yanıtlar "gizlenen yanıt" olarak katlanır.
- DM: takip edilmeyen birinden gelen hakaretli mesaj "Mesaj istekleri" kutusuna düşer.
- Uyarı sistemi: admin her 3 tweet kaldırdığında kullanıcı 24 saat tweet ve DM gönderemez.
- Şikayet: model, şikayet formunda kategoriyi önceden seçer.
- Düzeltmeler: admin etiket düzeltmeleri CSV'ye aktarılır (`text, madde, etiket`) ve yeniden eğitimde kullanılabilir.

## Eşikler

Etiket her zaman argmax'tır; raporlanan metrikler (`sonuclar/ozet_electra.json`, macro-F1 0.759) bu karara aittir.
`backend/src/main/resources/application.properties` içindeki `moderation.threshold.*` değerleri (0.53, 0.85) etiketi değiştirmez, yalnızca
etiketle ne yapılacağını belirler: otomatik işlem mi, admin onayı mı. Bu bir moderasyon politikasıdır ve ELECTRA için de geçerlidir:

- Tehdit precision'ı 0.675: modelin "tehdit" tahminlerinin yaklaşık üçte biri yanlış. Gizlemeden önce 0.85 güven istenir.
- Aşağılama precision'ı 0.48: tahminlerin yarıdan fazlası yanlış, otomatik işlem yapılmaz.

Kilitli testte ölçüm (Berkay, 17.255 satır; eşikler önceden belirlenmişti, test yalnızca betimleme için kullanıldı):

| Kural | Kapsam | Sonuç |
|---|---|---|
| Tehdit argmax (kuralsız) | 696 tweet | precision 0.675, gerçek tehditlerin 470/548'i (%86) |
| Tehdit ≥ 0.85: gizle | 494 tweet | precision 0.779, gerçek tehditlerin 385/548'i (%70); yanlış gizlenen 109 tweetin 79'u `yok`, 26'sı sövme |
| Güven < 0.53: otomatik işlem yok | 285 tweet (%1.7) | bu grupta doğruluk %41, geri kalanında %88.5 |

Eşiğin altında kalan gerçek tehditler gizlenmez ama `tck106_tehdit` etiketini alır, admin yine görür.

Sınıf kararını değiştiren eşik ayarı yapılmaz. Deneme modellerinin fold-0 logit'leri saklanmadı ve final model fold 0'ı da gördü.

## Notlar

- Model ağırlıkları yaklaşık 440 MB'tır ve `.gitignore` ile git dışında tutulur.
- torch dinamik int8 denendi. Apple Silicon CPU'da fp32'den yaklaşık 17 kat yavaştı ve API'si deprecated
  olduğu için kullanılmıyor. Etiket uyumu %99.3'tü.
