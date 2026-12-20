---
name: Hakaret Moderasyonlu Twitter Klonu
description: Eski Twitter düzeninde, beyaz temalı, içine Türkçe saldırgan dil modeli gömülü sosyal ağ
colors:
  twitter-blue: "#1d9bf0"
  twitter-blue-strong: "#0b78cc"
  twitter-blue-deep: "#0a6db8"
  link-blue: "#0a74c2"
  accent-soft: "rgba(29, 155, 240, 0.1)"
  ink: "#0f1419"
  slate: "#536471"
  slate-muted: "#5f6f7b"
  paper: "#ffffff"
  stage-fill: "#f7f9f9"
  hairline: "#eff3f4"
  hairline-strong: "#cfd9de"
  hover-wash: "rgba(15, 20, 25, 0.08)"
  overlay: "rgba(91, 112, 131, 0.4)"
  like-pink: "#f91880"
  danger-red: "#f4212e"
  danger-soft: "#fdeef0"
  danger-ink: "#a5121d"
  class-yok: "#00ba7c"
  class-yok-text: "#00845a"
  class-hedefsiz-kufur: "#ffcc00"
  class-hedefsiz-kufur-text: "#7a5c00"
  class-tck125-sovme: "#ff7a00"
  class-tck125-sovme-text: "#a84a00"
  class-tck106-tehdit: "#f4212e"
  class-tck106-tehdit-text: "#c4111b"
  class-tck216-asagilama: "#7856ff"
  class-tck216-asagilama-text: "#5a37e0"
typography:
  display:
    fontFamily: "-apple-system, BlinkMacSystemFont, \"Segoe UI\", Roboto, \"Helvetica Neue\", Arial, sans-serif"
    fontSize: "clamp(2.5rem, 4.4vw, 3.75rem)"
    fontWeight: 800
    lineHeight: 1.04
    letterSpacing: "-0.035em"
  headline:
    fontFamily: "-apple-system, BlinkMacSystemFont, \"Segoe UI\", Roboto, \"Helvetica Neue\", Arial, sans-serif"
    fontSize: "clamp(2rem, 3.4vw, 2.75rem)"
    fontWeight: 800
    lineHeight: 1.08
    letterSpacing: "-0.03em"
  title:
    fontFamily: "-apple-system, BlinkMacSystemFont, \"Segoe UI\", Roboto, \"Helvetica Neue\", Arial, sans-serif"
    fontSize: "20px"
    fontWeight: 800
    lineHeight: 1.2
  tweet-detail:
    fontFamily: "-apple-system, BlinkMacSystemFont, \"Segoe UI\", Roboto, \"Helvetica Neue\", Arial, sans-serif"
    fontSize: "23px"
    fontWeight: 400
    lineHeight: "28px"
  body:
    fontFamily: "-apple-system, BlinkMacSystemFont, \"Segoe UI\", Roboto, \"Helvetica Neue\", Arial, sans-serif"
    fontSize: "15px"
    fontWeight: 400
    lineHeight: "20px"
  label:
    fontFamily: "-apple-system, BlinkMacSystemFont, \"Segoe UI\", Roboto, \"Helvetica Neue\", Arial, sans-serif"
    fontSize: "13px"
    fontWeight: 700
    lineHeight: 1.4
  mono:
    fontFamily: "ui-monospace, \"SF Mono\", Menlo, monospace"
    fontSize: "13px"
    fontWeight: 400
rounded:
  xs: "4px"
  sm: "8px"
  md: "12px"
  lg: "16px"
  stage-card: "18px"
  stage: "28px"
  full: "9999px"
spacing:
  xs: "4px"
  sm: "8px"
  md: "12px"
  lg: "16px"
  xl: "24px"
  2xl: "48px"
  3xl: "64px"
components:
  button-primary:
    backgroundColor: "{colors.twitter-blue-strong}"
    textColor: "{colors.paper}"
    typography: "{typography.body}"
    rounded: "{rounded.full}"
    padding: "0 16px"
    height: "36px"
  button-primary-hover:
    backgroundColor: "{colors.twitter-blue-deep}"
    textColor: "{colors.paper}"
  button-primary-lg:
    backgroundColor: "{colors.twitter-blue-strong}"
    textColor: "{colors.paper}"
    rounded: "{rounded.full}"
    padding: "0 28px"
    height: "48px"
  button-ghost:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    rounded: "{rounded.full}"
    padding: "0 16px"
    height: "36px"
  button-ghost-hover:
    backgroundColor: "{colors.stage-fill}"
    textColor: "{colors.ink}"
  button-dark:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.paper}"
    rounded: "{rounded.full}"
    padding: "8px 18px"
  input:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    rounded: "{rounded.sm}"
    padding: "0 12px"
    height: "40px"
  nav-item:
    textColor: "{colors.ink}"
    rounded: "{rounded.full}"
    padding: "12px 16px"
  nav-item-hover:
    backgroundColor: "{colors.hover-wash}"
  tweet-card:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    typography: "{typography.body}"
    padding: "12px 16px"
  class-badge:
    typography: "{typography.label}"
    rounded: "{rounded.full}"
    padding: "1px 10px 1px 8px"
  modal:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    rounded: "{rounded.lg}"
    padding: "24px"
  stage:
    backgroundColor: "{colors.stage-fill}"
    rounded: "{rounded.stage}"
    padding: "56px 32px 32px"
---

# Design System: Hakaret Moderasyonlu Twitter Klonu

## Overview

**Creative North Star: "Tanıdık Akış, Görünür Hakem"**

Arayüz eski Twitter'ın kendisidir: beyaz zemin, mürekkep siyahı metin, tek bir Twitter mavisi ve ince saç çizgileriyle ayrılmış üç sütunlu akış. Kullanıcı ilk bakışta yeni bir ürün değil, bildiği bir sosyal ağ görür. Ayırt edici olan, moderasyon modelinin bu tanıdık düzenin içine sessizce yerleşmesidir: her gönderinin altında sınıf rozeti, uyarı penceresi, Hakem kartı ve admin kuyruğu, akışın kendi bileşenleriyle aynı dili konuşur.

Yoğunluk akış ölçeğindedir: 15px gövde, 12px/16px iç boşluk, 1px #eff3f4 ayırıcılar. Derinlik neredeyse yoktur; yapı gölgeyle değil çizgiyle ve açık gri (#f7f9f9) zeminle kurulur. Renk yalnız iki yerde konuşur: eylemlerde Twitter mavisi, model çıktısında beş sınıf rengi.

Kullanıcı tarafından açıkça reddedilen görsel yön: Liquid Glass (macOS 26) tarzı cam paneller ve duvar kâğıdı zemin. Yedeği silindi; geri getirilmez.

**Key Characteristics:**
- Beyaz zemin, tek vurgu rengi Twitter mavisi.
- Sistem yazı tipi yığını; başlıklar 800 ağırlıkta, sıkı satır aralığı.
- Hap biçimli (9999px) eylemler, 16px köşeli kaplar.
- Düz yüzeyler; ayrım 1px saç çizgisiyle.
- Sınıf renkleri yalnız model çıktısında, her biri dolgu + metin çifti olarak.

## Colors

Beyaz kâğıt üzerinde mürekkep ve tek bir mavi; sınıf renkleri yalnızca model kararını taşır.

### Primary
- **Twitter Mavisi** (twitter-blue): Metin taşımayan vurgular. Odak halkası, imleç rengi, girdi alt çizgisi, Hakem kartının sol şeridi, doğrulanmış/YZ rozeti, ilerleme çubuğu, bildirim noktası, sürükle bırak simgesi.
- **Güçlü Mavi** (twitter-blue-strong): Beyaz yazı taşıyan her mavi zemin. Birincil düğme, etkin adım numarası, "YZ" etiketi, kendi mesaj balonun. Beyaz metinle 4,6:1.
- **Derin Mavi** (twitter-blue-deep): Güçlü mavi düğmelerin üzerine gelme durumu; açık mavi avatar zemininde baş harf.
- **Bağlantı Mavisi** (link-blue): Beyaz zemin üzerindeki mavi metin bağlantıları ve "düzeltilmiş etiket" vurgusu.
- **Mavi Yıkama** (accent-soft): Seçili sohbet satırı, odaklanmış girdinin 3px halkası, sürükle bırak alanının üzerine gelme zemini, metin seçimi.

### Neutral
- **Mürekkep** (ink): Birincil metin; koyu düğme zemini; kod/CSV önizleme yüzeyi.
- **Arduvaz** (slate): İkincil metin. Kullanıcı adı, zaman, eylem simgeleri, açıklamalar.
- **Soluk Arduvaz** (slate-muted): Yer tutucu metin ve boş durum simgeleri.
- **Kâğıt** (paper): Sayfa zemini, kartlar, pencereler, opak üst çubuk.
- **Sahne Grisi** (stage-fill): Tanıtım sahnesi, araç demoları, Hakem tweeti zemini, hayalet düğme üzerine gelme.
- **Saç Çizgisi** (hairline): Tüm ayırıcılar; sütun kenarları, tweet altları, başlık altı.
- **Güçlü Saç Çizgisi** (hairline-strong): Kontrol kenarları. Hayalet düğme, girdi, alıntı kartı, "takip ediliyor" düğmesi, profil afişi yer tutucusu.
- **Üzerine Gelme Yıkaması** (hover-wash): Kenar çubuğu öğeleri, logo, sekmeler.
- **Perde** (overlay): Pencere arka planı.

### Tertiary (etkileşim ve hata)
- **Beğeni Pembesi** (like-pink): Yalnız beğeni eylemi.
- **Tehlike Kırmızısı** (danger-red): Silme/çıkış/bildir üzerine gelme, form hatası, karakter sınırı aşımı.
- **Tehlike Yıkaması / Tehlike Mürekkebi** (danger-soft, danger-ink): Ceza satırı ve form hata kutusu; açık pembe zemin üstünde koyu kırmızı metin.

### Model sınıfları
Her sınıfın bir dolgu tonu (nokta, çubuk, kenar, %12-14 zemin karışımı) ve bir metin tonu vardır. Şiddet sırası yeşil, sarı, turuncu, kırmızı; aşağılama mor.
- **Uygun** (class-yok / class-yok-text); retweet yeşiliyle aynı ton.
- **Hedefsiz küfür** (class-hedefsiz-kufur / class-hedefsiz-kufur-text).
- **Sövme, TCK 125** (class-tck125-sovme / class-tck125-sovme-text).
- **Tehdit, TCK 106** (class-tck106-tehdit / class-tck106-tehdit-text).
- **Aşağılama, TCK 216** (class-tck216-asagilama / class-tck216-asagilama-text).

### Named Rules
**The One Blue Rule.** Arayüzde tek vurgu rengi Twitter mavisidir. Sınıf renkleri yalnız model çıktısında (rozet, olasılık çubuğu, analiz merceği, kuyruk etiketi) görünür; süsleme, bölüm rengi veya düğme rengi olarak kullanılmaz.

**The White-On-Strong Rule.** Beyaz metin mavi zemine yalnız Güçlü Mavi (#0b78cc) üzerinde oturur. #1d9bf0 metin taşımayan vurgulara aittir.

**The Class Pair Rule.** Sınıf rengi metinde asla dolgu tonuyla yazılmaz; metin her zaman `-text` tonudur, zemin dolgu tonunun beyazla %12-14 karışımıdır (`color-mix(in srgb, var(--c) 12%, #fff)`).

## Typography

**Display Font:** Sistem yığını (-apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif)
**Body Font:** Aynı sistem yığını
**Label/Mono Font:** ui-monospace, "SF Mono", Menlo, monospace (yalnız kod/CSV önizlemesi)

**Character:** Tek aile, ağırlıkla hiyerarşi. Başlıklar 800 ağırlıkta ve negatif harf aralığıyla sıkı; gövde Twitter'ın 15px/20px akış ölçüsünde.

### Hierarchy
- **Display** (800, clamp(2.5rem, 4.4vw, 3.75rem), 1.04): Yalnız tanıtım sayfası ana başlığı. `text-wrap: balance`.
- **Headline** (800, clamp(2rem, 3.4vw, 2.75rem), 1.08): Tanıtım bölüm başlıkları. Adım başlıkları 32px/1.15.
- **Title** (800, 20px): Yapışkan sayfa başlığı, pencere başlığı, boş durum ve geçmiş başlığı. Analiz kararı 26px/800.
- **Tweet Detail** (400, 23px/28px): Tweet detay sayfasındaki ana metin; dar ekranda 20px ve 18px.
- **Body** (400, 15px/20px): Tweet metni, mesaj balonu, liste satırları. Kenar çubuğu öğeleri 20px; besteci textarea 20px. Tanıtım gövdesi 16-19px.
- **Label** (700, 13px): Rozetler (12-13px), eylem sayıları, meta, sahne başlığı, tablo başlığı. Sayılar `font-variant-numeric: tabular-nums`.

### Named Rules
**The Weight-Not-Face Rule.** Hiyerarşi tek sistem ailesi içinde ağırlık (400/700/800) ve boyutla kurulur; ikinci bir görüntü yazı tipi eklenmez.

**The Tabular Numbers Rule.** Olasılık, yüzde, F1 ve sayaç gibi her sayısal değer `tabular-nums` ile yazılır.

## Layout

Uygulama eski Twitter'ın üç sütunudur, ortalanmış en fazla 1280px: sol kenar çubuğu 275px, ana akış en fazla 600px, sağ sütun 400px (20px 30px iç boşluk). Kenar çubuğu ve sağ sütun `position: sticky` ve 100vh. Ana sütunun iki yanında 1px saç çizgisi bulunur. Kenar çubuğu tek kaynaktan `js/shell.js` ile çizilir.

Responsive iskelet (`css/features.css`):
- 1280px altı: kenar çubuğu 88px simge şeridi; etiketler gizlenir, "Gönder" düğmesi 52px yuvarlak `edit` simgesi olur.
- 1024px altı: sağ sütun kalkar, ana akış tam genişlik. Mesaj sayfasında sohbet paneli tam ekran açılır.
- 600px altı: kenar çubuğu 60px yüksekliğinde alt sekme çubuğu olur; Gönder düğmesi sağ altta 56px yüzen düğme.

Tanıtım sayfası 1200px kaba sahip iki sütunlu ızgaradır (`minmax(0,5fr) minmax(0,6fr)`, 64px boşluk). Sağ sütundaki sahne üst çubuğun 24px altına yapışır. 980px altında tek sütuna iner, sahne üst çubuğun altına yapışık kalır ve adım listesi gizlenir. Bölümler arası 120px üst boşluk.

Ritim 4'ün katlarıdır: tweet 12px 16px, başlık 16px, pencere 24px, boş durum 48px 24px.

## Elevation & Depth

Sistem düzdür. Uygulama yüzeyleri gölgesizdir; ayrım 1px saç çizgisi, #f7f9f9 zemin ve üzerine gelme yıkamalarıyla kurulur. Gölge yalnız ekrandan kalkan katmanlarda görünür: açılır menü, uyarı penceresi, yüzen düğme, bildirim balonu ve tanıtım sahnesindeki kartlar. Yapışkan başlık ve mobil alt çubuk, eski Twitter'daki gibi yarı saydam beyaz ve 12px bulanıklık kullanır; bu bir çubuk davranışıdır, yüzey malzemesi değildir.

### Shadow Vocabulary
- **Menü** (`box-shadow: 0 0 15px rgba(101, 119, 134, .2), 0 0 3px 1px rgba(101, 119, 134, .15)`): Retweet/alıntı açılır menüsü.
- **Pencere** (`box-shadow: 0 12px 40px rgba(15, 20, 25, .22)`): Tanıtım sahnesindeki uyarı penceresi.
- **Sahne kartı** (`box-shadow: 0 1px 2px rgba(15, 20, 25, .05), 0 6px 20px rgba(15, 20, 25, .06)`): Sahnedeki tweet; Hakem ve kuyruk kartları bunu `inset 0 0 0 1px #eff3f4` ile birleştirir.
- **Seçili adım** (`box-shadow: 0 1px 2px rgba(15, 20, 25, .06), 0 4px 16px rgba(15, 20, 25, .08)`): Tanıtım adım listesinde etkin adım.
- **Yüzen düğme** (`box-shadow: 0 4px 14px rgba(29, 155, 240, 0.4)`): Mobilde Gönder düğmesi.
- **Odak halkası** (`box-shadow: 0 0 0 3px rgba(29, 155, 240, 0.1)`): Odaklanmış girdi ve metin alanı, mavi kenarla birlikte.

### Named Rules
**The Hairline Rule.** Akıştaki yapı 1px #eff3f4 çizgiyle ayrılır; kartlara gölge verilmez. Gölge yalnız üstte açılan katmanlara aittir.

**The Bar-Only Blur Rule.** Bulanıklık yalnız akışın üzerinden kayan yapışkan çubuklarda (başlık, mobil alt çubuk) kullanılır. Panel, kart veya zemin cam efektiyle yapılmaz.

## Shapes

İki biçim dili vardır: eylemler hap, kaplar yumuşak dikdörtgen. Düğmeler, kenar çubuğu öğeleri, sekme olmayan çipler, rozetler ve arama kutusu 9999px. Tweet medyası, pencere, analiz merceği, analiz girdisi ve alıntı kartı 16px; iç kutular (alıntı, geçmiş dağılım kartı, menü) 12px; form girdisi ve bildirim kutusu 8px; YZ ve bot rozeti 4px. Avatarlar tam daire. Mesaj balonu 20px, gönderen tarafındaki alt köşesi 4px.

Tanıtım sahnesi daha yumuşaktır: sahne 28px (dar ekranda 22px), sahnedeki kartlar 18px, araç demoları 24px.

Kontroller 1px #cfd9de kenarla, ayırıcılar 1px #eff3f4 ile çizilir. Analiz girdisi ve tanıtım girdisi odakta mavi kenara geçer.

## Components

### Buttons
Tanıdık ve kendinden emin: kalın, hap biçimli, gösterişsiz.
- **Shape:** Tam hap (9999px).
- **Primary:** Güçlü Mavi zemin, beyaz 700/15px metin, 36px yükseklik, 0 16px; büyük boy 48px, 0 28px, 17px.
- **Hover / Focus:** Zemin Derin Mavi'ye geçer, 0.2s. Odakta 2px Twitter mavisi dış çizgi, 2px ofset.
- **Ghost:** Beyaz zemin, 1px #cfd9de kenar, mürekkep metin; üzerine gelince #f7f9f9.
- **Dark:** Mürekkep zemin, beyaz metin; uyarı penceresinde "yine de gönder" gibi onay eylemi.
- **Tehlike:** Metin tehlike kırmızısı; "takip ediliyor" düğmesi üzerine gelince #fdeef0 zemin, kırmızı metin.
- **Simge düğmesi:** 34px daire, arduvaz simge; üzerine gelince yıkama.

### Chips
- **Sınıf rozeti:** Hap, 12px/600, solda 7px renk noktası, metin sınıfın `-text` tonu, zemin dolgunun %12 karışımı, kenar %35 karışımı. "Admin onayı bekliyor" durum rozeti noktasızdır.
- **Örnek çipi:** 30px hap, 1px saç çizgisi kenar, beyaz zemin, üzerine gelince #f7f9f9.
- **Bölümlü seçici:** #eff3f4 hap ray, etkin seçenek beyaz ve hafif gölgeli.

### Cards / Containers
- **Tweet:** Kenarsız satır, 12px 16px, alt saç çizgisi, üzerine gelince `rgba(0,0,0,0.03)`. Eylem satırı en fazla 425px; yanıt maviye, retweet yeşile, beğeni pembeye döner.
- **Alıntı kartı:** 16px köşe, 1px #cfd9de kenar, 10px 12px.
- **Hakem yanıtı:** #f7f9f9 zemin, 1px saç çizgisi, 3px mavi sol şerit, 12px köşe.
- **Analiz merceği:** 16px köşe, sınıf dolgusunun %6 zemini ve %35 kenarı; karar 26px/800 sınıf metin tonunda; altında yığılmış 10px olasılık çubuğu.
- **Corner Style / Shadow Strategy:** Bkz. Shapes ve Elevation & Depth; akış kartları gölgesiz.

### Inputs / Fields
- **Style:** 40px yükseklik, 8px köşe, 1px #cfd9de kenar, beyaz zemin.
- **Focus:** Kenar Twitter mavisi + 3px Mavi Yıkama halkası.
- **Error:** Kenar tehlike kırmızısı; altında 13px kırmızı ipucu. Form hata kutusu #fdeef0 zemin, koyu kırmızı metin.
- **Besteci:** Kenarsız textarea, 20px, yer tutucu arduvaz.

### Navigation
- **Uygulama kenar çubuğu:** 20px öğeler, 26px Material Icons, 12px 16px hap; üzerine gelince yıkama, etkin öğe 700. Bildirim sayısı simgenin üzerinde 18px mavi rozet. Responsive davranış Layout'ta.
- **Yapışkan başlık:** 20px/800 başlık, `rgba(255,255,255,0.85)` + 12px bulanıklık, alt saç çizgisi.
- **Sekmeler:** Eşit genişlik, arduvaz metin; etkin sekme mürekkep, kalın, altında 4px mavi çizgi.
- **Tanıtım üst çubuğu:** 60px, opak beyaz, alt saç çizgisi; logo solda, bölüm bağlantıları arduvaz 600/15px hap, sağda Giriş yap (ghost) ve Hesap oluştur (primary). 980px altında bölüm bağlantıları gizlenir, iki eylem kalır.

### Uyarı penceresi
Gönderim öncesi model uyarısı: #5b7083 %40 perde, beyaz 16px köşeli kutu (en fazla 440px, 24px), 20px/800 başlık, ceza satırı #fff4f4 zemin üstünde koyu kırmızı, sağa yaslı hap düğmeler (ikincil + koyu).

### Tanıtım sahnesi
#f7f9f9 zeminde 28px köşeli yapışkan sahne. Üstte 13px/700 adım sayacı, içinde düzenlenebilir gerçek tweet kartı; kaydırdıkça olasılık çubukları, uyarı penceresi, Hakem kartı, admin kuyruğu ve düzeltme satırı aynı tweetin altında yanıt dizisi gibi birikir. Geride kalan kart opaklıkla değil, zemini şeffaf yapılıp metni arduvaza çekilerek soldurulur. Altında her zaman "Model çıktısı hukuki değerlendirme değildir."

### Motion
Uygulama geçişleri 0.2s varsayılan yumuşatma; renk ve zemin değişir, öğeler hareket etmez. Tanıtım sayfası `cubic-bezier(.16, 1, .3, 1)` ile .35-.7s; yeni katman 16px aşağıdan yükselerek gelir. Olasılık çubukları genişlikle dolar. `prefers-reduced-motion` altında animasyon ve kaydırma yumuşatması kapanır.

## Do's and Don'ts

### Do:
- **Do** beyaz metni yalnız Güçlü Mavi (#0b78cc) zemine koy; üzerine gelme Derin Mavi (#0a6db8).
- **Do** Twitter mavisini (#1d9bf0) odak halkası, imleç, girdi çizgisi, rozet ve şerit gibi metin taşımayan vurgularda kullan.
- **Do** her sınıf gösteriminde dolgu tonu + metin tonu çiftini ve `color-mix` %12-14 zeminini kullan.
- **Do** model sınıfının gösterildiği her yerde "Model çıktısı hukuki değerlendirme değildir" uyarısını görünür ya da `title` ile erişilebilir tut.
- **Do** akıştaki ayrımı 1px #eff3f4 çizgiyle kur; kartlar gölgesiz kalsın.
- **Do** yeni özellikleri mevcut stil sınıflarıyla (`style.css` + `css/features.css`) ekle; kenar çubuğunu `js/shell.js` dışında çizme.
- **Do** sayıları `tabular-nums` ile yaz.

### Don't:
- **Don't** Liquid Glass tarzı cam paneller, duvar kâğıdı zemin veya yarı saydam kart yüzeyleri kullanma; kullanıcı bu yönü reddetti.
- **Don't** koyu tema kalıntısı (siyah zemin, beyaz metin, siyah avatar kenarı) yeni yüzeye taşıma.
- **Don't** sınıf renklerini düğme, bölüm başlığı veya süs rengi olarak kullanma.
- **Don't** sınıf metnini sarı veya turuncu dolgu tonuyla yaz; okunmaz.
- **Don't** ikinci bir vurgu rengi veya ikinci bir görüntü yazı tipi ekleme.
- **Don't** ekranda kalıcı yüzeylere gölge ver; gölge yalnız menü, pencere ve yüzen düğmeye aittir.
