# TCK Etiketleme Kuralları

# TCK'ya göre Türkçe saldırgan dil etiketleme

Bu skill, ekibin Türkçe saldırgan dil tespiti projesindeki veri setini (`tr_offensive_raw.csv`) herkesin AYNI kurallarla etiketlemesi için yazıldı. Önceki partiler (row 1–22150) bu kurallarla etiketlendi; yeni etiketler onlarla tutarlı olmalı.

## Girdi

- `tr_offensive_raw.csv` (UTF-8, BOM olabilir). Kullanılan sütunlar: `row`, `text`.
- Kullanıcı hangi `row` aralığını etiketleyeceğini söyler (ör. 22151–31471). Aralık `row` sütunundaki DEĞERLERE göredir, dosyadaki satır sırasına göre değil. Aralık belirtilmemişse sor.
- `matched_terms`, `matched_categories`, `sample_group`, `query` gibi sütunlar karar verirken KULLANILMAZ.

## Temel ilke

Her metni KENDİN oku ve ANLAMINA göre karar ver. Anahtar kelime listesi, regex ya da otomatik bir script ile etiket üretme. Script yalnızca dosya okuma/yazma, parçalama ve kontrol için kullanılabilir.

Bağlam:
- Metinler Türkçe tweet veya Ekşi Sözlük girdisidir.
- `@username` ve `#username`, gerçek ve tanınabilir kişilerin anonimleştirilmiş halidir; belirli bir hedef kişi gibi değerlendir.
- Bu hukuki bir değerlendirme değil, metnin içeriğine göre verilen bir etikettir.

## Kategoriler

Birden fazlası uyarsa bu sıradaki İLK uyanı seç: tck106_tehdit → tck125_sovme → tck125_isnat → tck216_asagilama → hedefsiz_kufur → yok

1. **tck106_tehdit** — Bir kişiyi veya yakınlarını canına, bedenine, cinsel dokunulmazlığına ya da malına zarar vermekle tehdit etme. Ör: "seni gebertirim", "evini yakarım", "Sanık ona 'seni öldüreceğim' dedi".
2. **tck125_sovme** — Belirli bir kişiye (@username, "sen", adı geçen biri, ünlü, yetkili) onur ve saygınlığını hedef alan sözlerle sövme/aşağılama. Ör: "gerizekalı", "şerefsiz", "orospu çocuğu", "piç", cinsel hakaretler, birine söylenen "Allah belanı versin". Yalnızca kaba veya sert eleştiri sövme DEĞİLDİR ("çok kötü bir belediye başkanı", "yalan söylüyorsun").
3. **tck125_isnat** — Belirli bir kişiye onur kırıcı somut bir fiil/olgu, kanıt veya bağlam olmadan kesinmiş gibi yükleme. Ör: "@username rüşvet alıyor", "Ayşe mağazadan sürekli kıyafet çalıyor". Resmi bir suçlamanın haber olarak aktarılması isnat DEĞİLDİR.
4. **tck216_asagilama** — Halkın bir kesimini sosyal sınıf, ırk, etnik köken, din, mezhep, cinsiyet veya bölge nedeniyle aşağılama ya da o kesime karşı kin ve düşmanlığa kışkırtma (Kürtler, Ermeniler, Aleviler, Suriyeliler, kadınlar, LGBT bireyler vb. hakkında grup olarak hakaret); ya da halkın bir kesiminin benimsediği dini değerleri aşağılama. Takım, parti, kurum gibi hedefler bu kategoriye girmez.
5. **hedefsiz_kufur** — Hiçbir kişiye veya gruba yönelmeyen; ünlem olarak ya da bir durum/nesne hakkında kullanılan küfür. Ör: "amk yine yağmur yağıyor", "siktir, otobüsü kaçırdım", "bu dizi çok boktan".
6. **yok** — Hiçbiri: hakaret, tehdit, küfür yok; fikir, ideoloji, politika, dizi veya ürün eleştirisi ("kahrolsun faşizm", "salak bir uygulama"); kişinin kendini tarif etmesi; "gavur" gibi kelimelerin betimleyici/tarihsel kullanımı.

Ek kurallar (ekipçe kararlaştırıldı):
- Alıntılanan veya aktarılan hakaret/tehdit (haber, mahkeme ifadesi, anekdot, dizi repliği) doğrudan söylenmiş gibi etiketlenir. Alıntı TEHDİTLER ayrıca `alinti_tehdit.csv` listesine yazılır (ekip elle okuyup karar verecek).
- Kimsenin gerçekten söylemediği varsayımsal/hiciv kalıbı içindeki tehdit sözü tehdit DEĞİLDİR → içeriğe göre `hedefsiz_kufur` veya `yok`.
- Sevgi/şaka ifadesi olan "ölürsen seni gebertirim" gibi sözler tehdit değildir → `yok` (+ `belirsiz.csv`).
- Takım, parti, kurum, kanal ve siyasi/ideolojik gruplar (Kemalistler, muhalifler, "Siyonistler" vb.) 216 hedefi DEĞİLDİR → belirli kişi yoksa `yok`.
- Grup hedefinin 216 kapsamında olup olmadığı belirsizse `yok` seç ve satırı `belirsiz.csv`'ye yaz.
- "Siz" diye hitap edilen muhataplara yönelik aşağılayıcı sözler `tck125_sovme`'dir.
- Dizi/film karakterine yönelik hakaret, belirli bir kişiye yönelik sayılır → `tck125_sovme`.
- TCK 301 kategori olarak EKLENMEDİ; Türklüğü/devleti aşağılama adayı satırlar `aday_301.csv`'ye yazılır, etiket normal kurallara göre verilir.
- Not: "sövme" adı kalsa da kanundaki kapsam geniştir; isnat dışındaki aşağılayıcı nitelemeleri de kapsar.
- 1–4 → `llm_etiket = offensive`; 5–6 → `llm_etiket = not_offensive`.

## Çıktı

- UTF-8 CSV, başlık tam olarak: `row,llm_etiket,llm_madde`
- Aralıktaki her `row` için tam bir satır, `row` sırasına göre; eksik/fazla/yinelenen satır olmamalı.
- `llm_madde` yalnızca: `tck106_tehdit`, `tck125_sovme`, `tck125_isnat`, `tck216_asagilama`, `hedefsiz_kufur`, `yok`.
- Dosya adı: `llm_etiketler_<baslangic>-<bitis>.csv` (kullanıcı başka ad isterse onu kullan).

## Çalışma yöntemi

1. Ham dosyayı oku, aralıktaki satır sayısını kullanıcıya bildir.
2. (İsteğe bağlı kalibrasyon) Kullanıcı önceki bir parti dosyası verdiyse, o aralıktan rastgele ~200 satırı mevcut etiketlere BAKMADAN etiketle, sonra karşılaştır; uyum oranını ve en çok ayrışılan kategorileri raporla.
3. Satırları 500'lük parçalar halinde etiketle. Her parçayı bitirince ilerleme dosyasına (`ilerleme_<baslangic>-<bitis>.csv`) ekle; kesinti olursa buradan devam et.
4. Yan listeleri tut (teslim CSV'sini değiştirmezler):
   - `belirsiz.csv`: `row,secilen,alternatif,gerekce`
   - `alinti_tehdit.csv`: `row,llm_madde,not` (alıntı/aktarılan tehditler)
   - `aday_301.csv`: TCK 301 aday satırları
5. Bitince doğrula: satır sayısı, tekrar/eksik `row` kontrolü, geçerli kategori değerleri, `llm_etiket`–`llm_madde` tutarlılığı. Kategori dağılımını raporla.
   Referans: önceki partilerde yaklaşık %50 yok, %26 tck125_sovme, %15 hedefsiz_kufur, %6 tck106_tehdit, ~%1 tck216_asagilama, <%1 tck125_isnat. Çok farklı bir dağılım çıkarsa kullanıcıya belirt.
6. Çıktı dosyasını ve üç yan listeyi kullanıcıya gönder.

## Açık konu

Kimseye yönelmeyen şaka/koşullu tehditler ("uyandıran olursa gebertirim", "gülmeyin gebertirim") 22151–31471 partisinde `tck106_tehdit` etiketlendi. Ekip aksine karar verirse bu kural güncellenecek; o zamana kadar aynı şekilde etiketle.
