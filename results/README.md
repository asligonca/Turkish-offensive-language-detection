# Sonuçlar

- `deney_gunlugu.csv`: Bütün denemelerin kaydı: ayarlar, doğrulama ve test metrikleri. Şu an 37 satır var: 6 model × (4 ağırlık denemesi + final eğitim + kilitli test) ve ensemble'ın kilitli test satırı. Yeni denemeler eklenir, eskilerin üzerine yazılmaz.
- `egitim_yok20k_indeksler.csv`: Eğitim setinde tutulan satırların indeksleri (`yok` sınıfı 20.000'e indirildi). Bütün modeller bu dosyayı kullanır.
- `hata_analizi_<model>.csv`: Modelin kilitli testte en emin olduğu 50 yanlış tahmin. Sütunlar: metin, gerçek sınıf, tahmin, tahmin olasılığı, gerçek sınıfın olasılığı.
  - `hata_analizi_berturk.csv`
  - `hata_analizi_electra.csv`
  - `hata_analizi_electra_mc4.csv`
  - `hata_analizi_berturk_uncased.csv`
  - `hata_analizi_electra_mc4_uncased.csv`
  - `hata_analizi_ensemble.csv`
  - `hata_analizi_turkishbertweet.csv`
- `kontrol_seti_model_skorlari.csv`: 6 modelin ve ensemble'ın 300 satırlık insan kontrol setindeki skorları (doğruluk, macro-F1, ikili F1, kappa, sınıf F1'leri, emin/kararsız ayrımı).
- `kontrol_seti_tahminleri.csv`: Kontrol seti satırları için her modelin tahmini. Yalnızca `kontrol_id` ve tahminler; metin ve insan etiketi repo dışında tutulur.
- `grafikler/`: Her model için 6 PNG:
  - `<model>_epoch_<yöntem>.png`: 4 ağırlık yönteminin epoch bazında loss ve F1 eğrileri.
  - `<model>_epoch_final.png`: Final eğitimin loss eğrisi. Final eğitimde doğrulama seti olmadığı için F1 paneli boş.
  - `<model>_karisiklik_matrisi.png`: Kilitli test karışıklık matrisi (`ensemble_karisiklik_matrisi.png` dahil).
- `grafikler/SHAP/`: ELECTRA kararlarının SHAP açıklamaları (7 örnek) ve `ozet.csv` (örnek, tahmin, olasılık). Notebook: [../notebooks/08_shap_aciklanabilirlik.ipynb](../notebooks/08_shap_aciklanabilirlik.ipynb).

Doğan'ın MLP + SMOTE / ADASYN sonuçları ayrı klasörde: [../calisma_dogan/results/](../calisma_dogan/results/).
