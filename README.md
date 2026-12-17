# Türkçe Saldırgan Dil Tespiti

**Sosyal medya metinlerinde Türkçe hakaret tespiti: TCK 125 bağlamında ön inceleme ve içerik moderasyonu prototipi**

---

## Proje Hakkında

Trakya Üniversitesi Makine Öğrenmesi dersi projesidir. Türkçe sosyal medya metinlerinde saldırgan dil, Türk Ceza Kanunu'nun **TCK 106 (tehdit)**, **TCK 125 (hakaret)** ve **TCK 216 (halkı aşağılama)** maddelerine göre **5 sınıfta** tespit edilir: `yok`, `hedefsiz_kufur`, `tck125_sovme`, `tck106_tehdit`, `tck216_asagilama`. Veri ayrıntıları için bkz. [data/README.md](data/README.md), etiketleme kuralları için [docs/etiketleme_kurallari.md](docs/etiketleme_kurallari.md).

> **Not:** Başlangıçta 2 sınıflı (Hakaret/Temiz) planlanmıştı; TCK'ya göre 5 sınıfa geçildi, ikili sonuç (offensive/not_offensive) 5 sınıftan türetiliyor. Aşağıdaki 2 sınıflı tablo bu ilk planı gösterir.

Türkçe bir metnin (gönderi, yorum, mesaj) **hakaret** içerip içermediğini tahmin eden, platformdan bağımsız bir sınıflandırma sistemi. Her metin için sınıf, olasılık değeri ve karara etki eden kelimeler gösterilir.

| Sınıf | Tanım |
|---|---|
| **Hakaret** | Belirli bir kişiye yönelik onur kırıcı, aşağılayıcı ifadeler |
| **Temiz** | Hakaret veya saldırgan unsur içermeyen metinler |

> **Uyarı:** Bu sistem bir **karar destek aracıdır**. Çıktısı hukuki değerlendirme yerine geçmez; yalnızca *hakaret unsuru taşıma olasılığını* gösterir. Suç olup olmadığına yargı makamları karar verir.

---

## Uçtan Uca Akış

```mermaid
flowchart LR
    A["Veri<br/>Hazır setler + Toplanan veri"] --> B["Etiket<br/>Birleştirme"]
    B --> C["Önişleme<br/>Normalizasyon"]
    C --> D["Metin<br/>Temsili"]
    D --> E["Model<br/>Eğitimi"]
    E --> F["Değerlendirme"]
    F --> G["API + Web<br/>Arayüzü"]
```

---

## Veri

```mermaid
flowchart TB
    subgraph H["Hazır Veri Setleri"]
        O["OffensEval 2020 TR"]
        T["TROff"]
        M["Türkçe Nefret Söylemi 2"]
        G["Guardrail-TR"]
    end
    subgraph K["Toplanan Veri"]
        S["X (Twitter) API / YouTube API / Scraping"] --> L["Ekip tarafından<br/>elle etiketleme"]
    end
    H --> U["Ortak Etiket Şeması"]
    L --> U
    U --> D["Hakaret / Temiz"]
```

- Veri toplamada platformların kullanım koşullarına uyulur, yalnızca herkese açık içerik alınır.
- Kullanıcı adı, profil bilgisi ve kişisel veri **tutulmaz**.

**Önişleme:** URL ve @kullanıcı temizliği, Türkçe kurallara uygun küçük harfe çevirme (İ/ı), uzatılmış harflerin kısaltılması, gizlenmiş küfür yazımlarının normalizasyonu, tekrar eden kayıtların silinmesi.

---

## Modeller

```mermaid
flowchart LR
    X["Metin"] --> M1["Baseline<br/>TF-IDF + Lojistik Regresyon"]
    X --> M2["MLP"]
    X --> M3["1D CNN"]
    X --> M4["BiLSTM / GRU"]
    X --> M5["BERTurk"]
    M1 & M2 & M3 & M4 & M5 --> C["Karşılaştırma"]
```

**Ana metrik:** Macro F1. Ayrıca Precision, Recall, Hakaret sınıfı F1, ROC-AUC / PR-AUC ve karışıklık matrisi raporlanır.

---

## Uygulama Mimarisi

```mermaid
flowchart LR
    U["Kullanıcı"] -->|metin / dosya| W["Web Arayüzü"]
    W --> A["FastAPI<br/>Tahmin Servisi"]
    A --> M["Model"]
    M --> A
    A -->|sınıf + olasılık + vurgulu kelimeler| W
```

**Ekranlar:** Metin Analizi, Toplu Analiz, Model Karşılaştırma, Hakkında / Uyarı

Yalnızca Türkçe metinler desteklenir. Sistem platformları otomatik taramaz, girilen metinler saklanmaz.

---

## Ekip

| Üye | Birincil Odak |
|---|---|
| **Aslı Gonca** | Klasik modeller + arayüz (API, web arayüzü, açıklanabilirlik, deploy) |
| **Berkay Gündoğan** | BERTurk + elle kontrol seti (hiperparametre optimizasyonu, karşılaştırma, hata analizi) |
| **Doğan Orhun Tokdemir** | Veri (toplama, etiketleme, önişleme, etiket birleştirme) + MLP |

---

## Klasör Yapısı

```
app/        Web arayüzü ve API
data/       Veri notları ve etiket inceleme dosyaları (data/README.md)
docs/       Etiketleme kuralları
notebooks/  Eğitim ve analiz defterleri
results/    Deney günlüğü, indeksler, grafikler/
scripts/    Yardımcı betikler (etiketleme vb.)
CLAUDE.md   Proje kuralları
```

---

## Kaynaklar

1. [OffensEval 2020 – Türkçe (SemEval-2020 Task 12)](https://offenseval2020-tr.echo.directory/)
2. [Çöltekin (2020) – A Corpus of Turkish Offensive Language on Social Media](https://coltekin.github.io/offensive-turkish/)
3. [Mayda vd. – Türkçe Nefret Söylemi Veri Seti 2](https://github.com/imayda/turkish-hate-speech-dataset-2)
4. [Mayda, Diri, Dalyan (2021) – Türkçe Tweetler Üzerinde Nefret Söylemi Tespiti](https://dergipark.org.tr/tr/download/article-file/1664504)
5. [Guardrail-TR (YTÜ-CE-COSMOS)](https://huggingface.co/datasets/ytu-ce-cosmos/guardrail-tr)
6. [Şeker vd. (2025) – HATECAT-TR, Findings of EMNLP 2025](https://aclanthology.org/2025.findings-emnlp.1393.pdf)

