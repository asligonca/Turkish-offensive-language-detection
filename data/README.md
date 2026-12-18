# Veri

Büyük veri dosyaları repoda tutulmaz; Google Drive'dadır:
https://drive.google.com/drive/folders/13dnFHAcZqo3VfcHhCZYMvhmUcq7UPduD

## birlesik_dataset.csv

- **88.517 satır**
- Row 1–50.000: yeni çekilen veri
- Row 50.001+: `tr_offensive_raw` etiketleri
- Etiketi kararsız olan 2.275 satır çıkarıldı.

### Sınıflar (5)

`yok`, `hedefsiz_kufur`, `tck125_sovme`, `tck106_tehdit`, `tck216_asagilama`

`tck125_isnat` sınıfı çok az örnek içerdiği için çıkarıldı.

### Eğitimde `yok` sınıfı

Eğitim setinde `yok` sınıfı 20.000'e indirilir (hocanın isteği: toplam ~30k `yok`). Test seti dokunulmadan kalır.

## etiket_inceleme/

Etiketleme sürecinden gelen inceleme dosyaları: `llm_etiketler_22151-31471.csv` (LLM etiketleri), `alinti_tehdit.csv`, `belirsiz.csv`, `aday_301.csv`. Kurallar için bkz. [docs/etiketleme_kurallari.md](../docs/etiketleme_kurallari.md).

## Etiketleme katkıları

| Veri | Satır aralığı | Etiketleyen | Dosya |
|---|---|---|---|
| Eski veri (tr_offensive_raw) | row 22151–31471 | Berkay | `etiket_inceleme/llm_etiketler_22151-31471.csv` |
| Yeni veri (birleşik 1. kısım) | row 32000–40000 | Berkay | `etiket_inceleme/llm_etiketler_yeni_32000-40000.csv` (8.001 satır; 8.000'i `birlesik_dataset.csv`'deki son etiketle aynı) |
| Diğer aralıklar | — | Aslı / Doğan (doldurulacak) | — |
