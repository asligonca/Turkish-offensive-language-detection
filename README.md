# Türkçe Saldırgan Dil Tespiti

**Sosyal medya metinlerinde Türkçe saldırgan dil tespiti: TCK 106, 125 ve 216 bağlamında ön inceleme ve içerik moderasyonu prototipi**

---

## Proje Hakkında

Bu proje Trakya Üniversitesi Makine Öğrenmesi dersi için hazırlandı. Türkçe sosyal medya metinleri, Türk Ceza Kanunu'nun üç maddesine göre **5 sınıfa** ayrılır: **TCK 106 (tehdit)**, **TCK 125 (hakaret)** ve **TCK 216 (halkı aşağılama)**.

| Sınıf | Tanım |
|---|---|
| `tck106_tehdit` | Bir kişiyi canına, bedenine veya malına zarar vermekle tehdit etme |
| `tck125_sovme` | Belirli bir kişiye onur kırıcı sözlerle sövme |
| `tck216_asagilama` | Halkın bir kesimini etnik köken, din, mezhep, cinsiyet, bölge veya sosyal sınıf nedeniyle aşağılama |
| `hedefsiz_kufur` | Kimseye yönelmeyen, ünlem olarak ya da bir durum hakkında kullanılan küfür |
| `yok` | Hakaret, tehdit veya küfür yok |

İkili sonuç (offensive / not_offensive) 5 sınıftan türetilir. Tehdit, sövme ve 216 → offensive. Hedefsiz küfür ve yok → not_offensive.

> **Not:** Başlangıçta 2 sınıflı (Hakaret/Temiz) bir sistem planlanmıştı. Proje TCK maddelerine göre 5 sınıfa geçti. `tck125_isnat` sınıfında çok az örnek (562) olduğu için bu sınıf çıkarıldı.

**Proje raporu:** [rapor/ProjeRaporu_TurkceSaldirganDilTespiti.docx](rapor/ProjeRaporu_TurkceSaldirganDilTespiti.docx) · **Sunum:** [rapor/Sunum_TurkceSaldirganDilTespiti.pdf](rapor/Sunum_TurkceSaldirganDilTespiti.pdf)

Veri ayrıntıları için bkz. [data/README.md](data/README.md). Etiketleme kuralları için bkz. [docs/etiketleme_kurallari.md](docs/etiketleme_kurallari.md).

> **Uyarı:** Bu sistem bir **karar destek aracıdır**. Etiketler hukuki bir değerlendirme değildir; metnin içeriğine göre verilir. Bir ifadenin suç olup olmadığına yargı makamları karar verir.

---

## Sonuçlar (kilitli test seti, 17.255 satır)

Bütün modeller aynı bölmeyle (`bolme.pkl`) eğitildi ve aynı kilitli test setinde bir kez değerlendirildi. Ana metrik **5 sınıf macro-F1**'dir.

| Model | Macro-F1 | İkili F1 | yok | hedefsiz | sövme | tehdit | 216 |
|---|---|---|---|---|---|---|---|
| **Ensemble (6 transformer, eşit ağırlık)** | **0,768** | **0,901** | 0,933 | 0,831 | 0,848 | 0,753 | 0,476 |
| ELECTRA (ağırlıksız) | 0,759 | 0,895 | 0,929 | 0,816 | 0,836 | 0,756 | 0,459 |
| ELECTRA mC4 (focal) | 0,754 | 0,894 | 0,928 | 0,817 | 0,834 | 0,757 | 0,435 |
| BERTurk uncased (focal) | 0,751 | 0,894 | 0,927 | 0,818 | 0,835 | 0,737 | 0,438 |
| BERTurk (karekök balanced) | 0,742 | 0,885 | 0,919 | 0,811 | 0,827 | 0,700 | 0,454 |
| TurkishBERTweet (ağırlıksız) | 0,739 | 0,885 | 0,923 | 0,803 | 0,819 | 0,742 | 0,410 |
| ELECTRA mC4 uncased (karekök balanced) | 0,736 | 0,886 | 0,919 | 0,814 | 0,830 | 0,701 | 0,417 |
| TF-IDF + LogReg | 0,692 | 0,857 | 0,912 | 0,771 | 0,772 | 0,682 | 0,322 |
| BERTurk [CLS] + MLP + ADASYN | 0,582 | 0,790 | 0,836 | 0,563 | 0,680 | 0,576 | 0,254 |

Ayrıntılı kayıtlar: [results/deney_gunlugu.csv](results/deney_gunlugu.csv) ve [calisma_dogan/SONUCLAR.md](calisma_dogan/SONUCLAR.md).

- Altı transformer modelinin olasılıklarının eşit ağırlıklı ortalaması (önceden belirlenmiş kural, ağırlık araması yok) en iyi tek modeli 0,9 puan geçti.
- İnce ayarlı tek transformer modelleri en iyi klasik modelden 4–7 puan, ensemble yaklaşık 8 puan daha iyi.
- En zor sınıf `tck216_asagilama`. Bütün modellerde gerçek 216 satırlarının yaklaşık %40'ı sövme diye tahmin ediliyor.
- Uncased sürümler tutarlı bir fark yaratmadı: BERTurk'te +0,009, ELECTRA mC4'te −0,018. Küçük harfli metni cased modele vermenin etkisi küçük.
- Her modelde doğrulama ve test skorları birbirine yakın. Bu, bölmede sızıntı olmadığını gösteriyor.

---

## Uçtan Uca Akış

```mermaid
flowchart LR
    A["Veri toplama<br/>X (Twitter), Ekşi Sözlük"] --> B["Anonimleştirme<br/>@kullanıcı → [USER]"]
    B --> C["Etiketleme<br/>TCK kuralları + insan kontrolü"]
    C --> D["Önişleme<br/>clean_text"]
    D --> E["Bölme<br/>bolme.pkl"]
    E --> F["Model eğitimi"]
    F --> G["Değerlendirme<br/>kilitli test"]
    G --> H["API + Web arayüzü"]
```

---

## Veri

- **88.517 satır** (`birlesik_dataset.csv`, Drive'da tutulur). Yeni toplanan veri ile önceki `tr_offensive_raw` etiketleri birleştirildi.
- **Etiketleme:** Etiketler, [kural setiyle](docs/etiketleme_kurallari.md) yönlendirilen Claude Opus 5.5 (Anthropic) ile verildi; kalitesi iki insan kontrolüyle ölçüldü (aşağıda).
- Veri platformların kullanım koşullarına uygun olarak toplandı ve yalnızca herkese açık içerik alındı. Kullanıcı adları `[USER]` / `@username` ile maskelendi, kimlik bilgisi tutulmadı.
- **Bölme:** Neredeyse aynı metinler aynı grupta tutuldu (StratifiedGroupKFold). Sonuçta 70.455 satırlık eğitim seti (5 fold) ve 17.255 satırlık kilitli test seti oluştu.
- **Eğitimde `yok` sınıfı:** 40.803 satırdan 20.000'e indirildi ([results/egitim_yok20k_indeksler.csv](results/egitim_yok20k_indeksler.csv)). Test setine dokunulmadı.

**Etiket kalitesi:**
- **Kappa seti (100 satır):** Doğan LLM'in etiketlediği 200 satırı etiketledi (bu sırada LLM etiketi ekranda görünüyordu); Berkay bunların 100'ünü hiçbir etiketi görmeden etiketledi. Ortak 100 satırda Berkay–LLM κ = 0,82, Doğan–LLM κ = 0,57, Berkay–Doğan κ = 0,56. Doğan–LLM değeri, LLM etiketi görülerek etiketlendiği için bağımsız bir ölçüm değildir.
- **İnsan kontrol seti (300 satır, eğitimde kullanılmadı):** İnsan ile LLM etiketleri arasında κ = 0,56 çıktı. Modeller insan etiketine göre neredeyse LLM kadar başarılı: en iyi model ELECTRA macro-F1 0,64 (LLM 0,64, LogReg 0,56). Ayrışmanın büyük kısmı hafif küçümseme ifadelerinden geliyor: LLM bunlara "sövme", insan "yok" dedi.

---

## Modeller

```mermaid
flowchart LR
    X["Metin"] --> K["Klasik modeller<br/>TF-IDF + NB / ağaçlar / LogReg"]
    X --> V["BERTurk [CLS] vektörü + MLP<br/>SMOTE / ADASYN"]
    X --> T["İnce ayarlı transformerlar<br/>BERTurk · ELECTRA · ELECTRA mC4 · TurkishBERTweet<br/>+ BERTurk ve mC4 uncased"]
    K & V & T --> C["Karşılaştırma<br/>kilitli test"]
    T --> E["Ensemble<br/>6 modelin eşit ağırlıklı ortalaması"]
```

**Transformer ayarları:** HF Trainer, en fazla 3 epoch, early stopping (patience 1), max_len 128, batch 32, fp16, seed 42. Öğrenme oranı BERTurk ve TurkishBERTweet için 2e-5, ELECTRA modelleri için 5e-5.

**Sınıf dengesizliği:** Her model için dört ağırlık yöntemi denendi: ağırlıksız, balanced, karekök balanced ve focal loss (γ=2). Seçim fold 0 doğrulama setinde yapıldı.

**Metrikler:** 5 sınıf macro-F1 (ana metrik), ikili macro-F1, sınıf bazında F1, karışıklık matrisi.

---

## Uygulama Mimarisi

Uygulamanın kendisi, kurulumu ve ekran görüntüleri: [app/README.md](app/README.md).

```mermaid
flowchart LR
    U["Kullanıcı"] -->|metin / dosya| W["Web Arayüzü"]
    W --> A["FastAPI<br/>Tahmin Servisi"]
    A --> M["Model"]
    M --> A
    A -->|sınıf + olasılık + SHAP açıklaması| W
```

**Ekranlar:** Akış (sınıf rozetleri, Hakem yanıtları), gönderim öncesi uyarı, tweet analizi ("Neden bu sonuç?" SHAP açıklaması), mesaj istekleri, admin inceleme kuyruğu, toplu analiz.

Uygulamada ELECTRA kullanılır (ensemble 6 model ve 6 kat işlem demek). 15 kabul senaryosu ELECTRA'lı uygulamada denendi ve geçti; tek tahmin GPU'da (Apple M2, MPS) ortalama 22 ms, CPU'da 54 ms: [app/tests/kabul/](app/tests/kabul/). Yalnızca Türkçe metinler desteklenir. Sistem platformları otomatik taramaz.

---

## Ekip

| Üye | Birincil Odak |
|---|---|
| **Aslı Gonca** | Klasik modeller, veri birleştirme ve bölme, uygulama (moderasyon servisi, web arayüzü, SHAP entegrasyonu, kabul testleri) |
| **Berkay Gündoğan** | Transformer modelleri (BERTurk, ELECTRA, ELECTRA mC4, TurkishBERTweet, uncased denemeler), ağırlık denemeleri, ensemble, hata analizi, SHAP analizi, etiket kontrol setleri |
| **Doğan Orhun Tokdemir** | Veri toplama aracı, etiketleme, önişleme, BERTurk vektörü + MLP + SMOTE/ADASYN |

---

## Klasör Yapısı

```
app/            Web arayüzü, moderasyon servisi, kabul testleri
rapor/          Proje raporu (Word) ve sunum (PDF)
calisma_asli/   Klasik modeller ve ön deneyler
calisma_dogan/  BERTurk [CLS] + MLP, SMOTE / ADASYN denemeleri
data/           Veri notları ve etiket inceleme dosyaları (data/README.md)
docs/           Etiketleme kuralları
notebooks/      Eğitim defterleri
results/        Deney günlüğü, indeksler, hata analizleri, grafikler/
scripts/        label_offensive_jev.py: TypeSafe Jev ile otomatik etiketleme denemesi (vazgeçildi; final etiketler Claude ile verildi)
CLAUDE.md       Proje kuralları
```

**Notebook'lar:**

| Dosya | Model |
|---|---|
| `notebooks/04_berturk.ipynb` | BERTurk (diğer transformer defterlerinin şablonu) |
| `notebooks/05_electra.ipynb` | ELECTRA |
| `notebooks/05b_turkishbertweet_ortak.ipynb` | TurkishBERTweet |
| `notebooks/05c_electra_mc4.ipynb` | ELECTRA mC4 |
| `notebooks/05d_berturk_uncased.ipynb` | BERTurk uncased |
| `notebooks/05e_electra_mc4_uncased.ipynb` | ELECTRA mC4 uncased |
| `notebooks/07_kontrol_ensemble.ipynb` | Kontrol seti değerlendirmesi ve ensemble (eğitim yok) |
| `notebooks/08_shap_aciklanabilirlik.ipynb` | ELECTRA kararlarının SHAP ile açıklanması |
| `calisma_asli/hakaret_siniflandirma_5sinif.ipynb` | Klasik modeller (TF-IDF + NB / doğrusal / ağaçlar) |
| `calisma_dogan/06_mlp_smote.ipynb` | BERTurk [CLS] + MLP + SMOTE / ADASYN |

---

## Kaynaklar

1. [OffensEval 2020 – Türkçe (SemEval-2020 Task 12)](https://offenseval2020-tr.echo.directory/)
2. [Çöltekin (2020) – A Corpus of Turkish Offensive Language on Social Media](https://coltekin.github.io/offensive-turkish/)
3. [Mayda vd. – Türkçe Nefret Söylemi Veri Seti 2](https://github.com/imayda/turkish-hate-speech-dataset-2)
4. [Mayda, Diri, Dalyan (2021) – Türkçe Tweetler Üzerinde Nefret Söylemi Tespiti](https://dergipark.org.tr/tr/download/article-file/1664504)
5. [Guardrail-TR (YTÜ-CE-COSMOS)](https://huggingface.co/datasets/ytu-ce-cosmos/guardrail-tr)
6. [Şeker vd. (2025) – HATECAT-TR, Findings of EMNLP 2025](https://aclanthology.org/2025.findings-emnlp.1393.pdf)
7. [BERTurk – dbmdz/bert-base-turkish-cased](https://huggingface.co/dbmdz/bert-base-turkish-cased)
8. [Turkish ELECTRA – dbmdz/electra-base-turkish-cased-discriminator](https://huggingface.co/dbmdz/electra-base-turkish-cased-discriminator)
9. [TurkishBERTweet – VRLLab/TurkishBERTweet](https://huggingface.co/VRLLab/TurkishBERTweet)
