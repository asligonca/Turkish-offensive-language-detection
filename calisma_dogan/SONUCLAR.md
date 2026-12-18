# BERTurk [CLS] + MLP — 216 için SMOTE / ADASYN sonuçları

**Kurulum:** `dbmdz/bert-base-turkish-cased`, ince ayar yok. Her metnin son katman [CLS] vektörü alındı (768 boyut, max_len 128). Üstüne sklearn MLP eğitildi: 256 gizli nöron, Adam, iç doğrulamada macro-F1 ile erken durdurma.
Bölme `bolme.pkl`, eğitim verisi `egitim_yok20k_indeksler.csv`. Denemelerde fold 1–4 ile eğitildi (39.894 satır), fold 0'ın tamamı ile doğrulandı (13.911 satır).
Çoğaltma yalnızca eğitim kısmına uygulandı ve sadece `tck216_asagilama` sınıfına: yaklaşık 650 örnekten 4.000'e çıkarıldı. Her yöntem 3 tohumla (42, 43, 44) çalıştırıldı, tablolarda ortalama ± std var. Çalıştırma Kaggle'da 2×T4 GPU ile yapıldı.

## Fold 0 doğrulama (3 tohum, ortalama ± std)

| Yöntem | macro-F1 (5 sınıf) | ikili F1 | F1 yok | F1 hedefsiz_kufur | F1 tck125_sovme | F1 tck106_tehdit | **F1 tck216** | P / R tck216 (seed 42) |
|---|---|---|---|---|---|---|---|---|
| Çoğaltmasız | 0,576 ± 0,011 | 0,790 ± 0,015 | 0,831 | 0,585 | 0,665 | 0,596 | **0,201 ± 0,002** | 0,43 / 0,13 |
| SMOTE | 0,583 ± 0,013 | 0,794 ± 0,009 | 0,832 | 0,579 | 0,661 | 0,590 | **0,253 ± 0,046** | 0,24 / 0,36 |
| ADASYN | 0,584 ± 0,008 | 0,794 ± 0,005 | 0,834 | 0,595 | 0,658 | 0,580 | **0,252 ± 0,011** | 0,19 / 0,32 |

## Final: ADASYN, tüm eğitim verisi (49.652 satır), kilitli test (17.255 satır, bir kez)

| macro-F1 | ikili F1 | F1 yok | F1 hedefsiz_kufur | F1 tck125_sovme | F1 tck106_tehdit | F1 tck216 |
|---|---|---|---|---|---|---|
| **0,582** | **0,790** | 0,836 | 0,563 | 0,680 | 0,576 | 0,254 |

Test sonuçları fold 0 sonuçlarıyla neredeyse aynı. Bu, aşırı uyum ya da sızıntı olmadığını gösteriyor.

## Yorum
1. **SMOTE ve ADASYN, 216 F1'ini yaklaşık 0,20'den 0,25'e çıkardı (+0,05).** Artış recall'dan geliyor: 216'ları yakalama oranı 0,13–0,15'ten 0,32–0,36'ya yükseldi. Buna karşılık precision düştü (0,43'ten yaklaşık 0,2'ye). Yani model artık daha çok "216" diyor ama bunların çoğu yanlış.
2. **Genel macro-F1'deki artış çok küçük (+0,007).** Bu fark tohumlar arasındaki oynamayla (std yaklaşık 0,01) aynı büyüklükte, yani anlamlı değil. Diğer sınıfların skorları neredeyse hiç değişmedi.
3. **SMOTE ile ADASYN arasında fark yok.** Final için ADASYN seçildi çünkü ortalaması 0,0008 daha yüksekti. ADASYN tohumlar arasında daha kararlı (216 std'si 0,011'e karşı SMOTE'ta 0,046).
4. **Karışıklık matrisine göre 216'nın en büyük sorunu 125 ile karışması.** Gerçek 216 örneklerinin %48'i `tck125_sovme` olarak tahmin ediliyor.
5. **Fine-tune edilmiş BERTurk'le karşılaştırma** (04, fold 0): macro-F1 0,73–0,74, 216 F1 0,37–0,44. Dondurulmuş [CLS] + MLP bunun yaklaşık 0,16 macro-F1 gerisinde. Çoğaltma da 216'da bu açığı kapatmıyor. **Sonuç:** sentetik örnek üretmek ince ayarın yerini tutmuyor. Asıl kazanç, BERT'in ağırlıklarının görev için eğitilmesinden geliyor.

## Dosyalar
- `results/deney_gunlugu_mlp_smote.csv`: 11 satır (9 deneme, final eğitim, kilitli test). Sütunlar ana `results/deney_gunlugu.csv` ile aynı, ek olarak `cogaltma_yontemi`, `seed` ve 216 için precision/recall var.
- `results/ozet_mlp_smote.csv`: yöntem başına ortalama ± std.
- `results/grafikler/mlp_berturk_cls_karsilastirma.png`, `results/grafikler/mlp_berturk_cls_karisiklik_matrisi.png`, epoch grafikleri.
- `results/hata_analizi_mlp_berturk_cls.csv`: kilitli testte modelin en emin olduğu 50 yanlış tahmin.
