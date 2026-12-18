# calisma_dogan — BERTurk [CLS] + MLP, 216 için SMOTE / ADASYN

Doğan'ın çalışma klasörü. Notebook bütün çıktılarını bu klasörün altına yazar ve reponun diğer kısımlarına dokunmaz.

**Sonuçlar ve yorum:** [SONUCLAR.md](SONUCLAR.md). Kısaca: kilitli testte macro-F1 0,582, ikili F1 0,790, 216 F1 0,254. Çoğaltma 216 F1'ini 0,20'den 0,25'e çıkardı ama macro-F1'e etkisi gürültü düzeyinde kaldı.

## Dosyalar
| Yol | İçerik | Repoda |
|---|---|---|
| `06_mlp_smote.ipynb` | Vektör çıkarma, 3 yöntem × 3 tohum deneme, final model, kilitli test | ✔ |
| `SONUCLAR.md` | Tablolar ve yorum | ✔ |
| `results/deney_gunlugu_mlp_smote.csv` | 11 satır: 9 deneme, final eğitim, kilitli test. Ana `results/deney_gunlugu.csv` ile aynı sütunlar (ek olarak `cogaltma_yontemi`, `seed`, 216 precision/recall) | ✔ |
| `results/ozet_mlp_smote.csv` | Yöntem başına ortalama ± std (fold 0) | ✔ |
| `results/hata_analizi_mlp_berturk_cls.csv` | Kilitli testte modelin en emin olduğu 50 yanlış tahmin | ✔ |
| `results/grafikler/` | Karşılaştırma, karışıklık matrisi, epoch grafikleri | ✔ |
| `vektorler/berturk_cls_len128.npz` | Kaydedilmiş [CLS] vektörleri (~210 MB) | ✘ (.gitignore) |
| `models/mlp_berturk_cls_final/` | Final model: scaler + MLP (`joblib`) | ✘ (.gitignore) |

## Yeniden çalıştırma
- **Kaggle:** Veri setine `bolme.pkl` ve `egitim_yok20k_indeksler.csv` dosyalarını ekle, GPU T4 ×2 ve Internet'i aç. Önce `KUCUK_DENEME = True` ile dene, sonra `False` yapıp Save & Run All de. Toplam yaklaşık 20 dakika sürer.
- **Yerel:** `bolme.pkl` dosyasını repo klasörünün yanındaki `../hakaret_proje_dosyalari/` klasörüne koy. `vektorler/` doluysa vektörler yeniden çıkarılmaz ve denemeler CPU'da dakikalar sürer.
- `birlesik_dataset.csv` isteğe bağlı: `bolme.pkl` temizlenmiş metni zaten içeriyor.
- Kilitli test aynı model için ikinci kez çalıştırılmaz (`TEST_TEKRAR_IZNI = False`).

Okunan ortak dosyalar (yalnızca okunur): `bolme.pkl`, `results/egitim_yok20k_indeksler.csv`.
