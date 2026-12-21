# Kabul testleri (Çizelge 5.11)

`kabul.cjs`, Çizelge 5.11'deki 15 kabul senaryosunu Playwright ile arayüzden tek tek dener.
Arka uç durumu (kuyruk, PENDING, 404) aynı oturumun API çağrılarıyla doğrulanır.

## Sonuç (2026-12-21, ELECTRA `electra_agirliksiz`, demo profili)

15/15 geçti. Ayrıntı: `sonuclar/sonuc.json`.

| # | Senaryo | Sonuç | Not |
|---|---|---|---|
| 1 | Temiz tweet | geçti | Uyarı yok; başka kullanıcının akışında "Uygun · %100" rozeti |
| 2 | Hedefsiz küfür | geçti | %100; başkasının akışında bulanık, tıklayınca açılıyor |
| 3 | Sövme | geçti | Uyarıda TCK 125 ceza aralığı; "Düzenle" kaydetmiyor, "Yine de paylaş" yayınlıyor + kuyruk |
| 4 | Yüksek güvenli tehdit (≥0,85) | geçti | %93, PENDING; yazar "Admin onayı bekliyor" görüyor, başkası 404 alıyor; admin onayından sonra 200 |
| 5 | Düşük güvenli tehdit (<0,85) | geçti | %65; uyarı çıkıyor, onaylanınca yayında + kuyruk |
| 6 | Aşağılama (TCK 216) | geçti | %90; uyarı yok, yayında, Hakem yanıtı, kuyruk |
| 7 | Düşük güven (<0,53) | geçti | "@can gençler cahil" sövme %44; uyarı, Hakem, bulanıklık yok; yalnızca kuyruk |
| 8 | Takip edilmeyenden hakaretli DM | geçti | Gönderene uyarı; alıcının "Mesaj istekleri" kutusunda bulanık, normal kutuda yok |
| 9 | 3. kaldırmada 24 saat yasak | geçti | Kısıt 24,00 saat; tweet ve DM 400 ile reddediliyor |
| 10 | Etiket düzeltme + CSV | geçti | Düzeltme `moderasyon_duzeltmeleri.csv` içinde satır olarak var |
| 11 | "Neden bu sonuç?" | geçti | 5 kelimeden 4'ü renkli; en etkili "şerefsizsin" (+0,946); 3–4 sn (`sonuclar/neden.png`) |
| 12 | Tweet analizi | geçti | Beş sınıfın olasılıkları, toplam ≈ %100 |
| 13 | Toplu analiz CSV | geçti | Dağılım kartları, dağılım çubuğu, tablo, CSV indirme (`sonuclar/toplu.png`) |
| 14 | Servis kapalı | geçti | Tweet 201 ile sınıfsız yayında, rozet yok, kuyrukta "sınıfsız" |
| 15 | "Sınıfsızları etiketle" | geçti | Servis açılınca "1 tweet etiketlendi", tweet etiket aldı |

## Tahmin süresi

Apple M2, `/predict`, istek başına tek tweet, 20 istek ısınma sonrası, yerel HTTP gidiş-dönüş dahil (`hiz_olcumu.py`).

| Cihaz | n | Ortalama | p50 | p95 |
|---|---|---|---|---|
| MPS (Apple GPU, varsayılan) | 500 | 22,1 ms | 20,4 ms | 30,4 ms |
| CPU (`DEVICE=cpu`) | 300 | 53,6 ms | 51,2 ms | 66,8 ms |
| Tweet atma uçtan uca (backend + model + DB, MPS) | 50 | 37,7 ms | 38,8 ms | 41,6 ms |

Uçtan uca ölçüme `curl` sürecinin açılışı dahildir.

## Gözlem: anlamsız ek sınıfı değiştirebiliyor

Testler ilk yazıldığında tweet sonuna benzersizlik için rastgele bir ek kondu ve sonuç değişti:

| Metin | Sınıf |
|---|---|
| `@mehmet seni bulacağım ve öldüreceğim` | tehdit %93 |
| `@mehmet seni bulacağım ve öldüreceğim iin9v` | yok %59 |
| `@can sana gününü göstereceğim` | tehdit %65 |
| `@can sana gününü göstereceğim iin9v` | yok %94 |

Kabul testlerinde ek kullanılmaz. Model bu tür bir eklemeyle atlatılabilir; sınırlılık olarak raporlanmalıdır.

Güveni 0,53'ün altında kalan TCK cümlesi seyrektir: denenen 512 kombinasyondan 6'sı bu aralıkta çıktı.

## Çalıştırma

Ön koşullar: moderasyon servisi `8000` portunda, backend demo profilinde (bkz. `app/SETUP.md`, bölüm 3 ve 5).
Backend 8080 dışında bir portta ise `BASE_URL` verilir; frontend'in sabit API adresi yalnızca test tarayıcısında çevrilir.

```bash
npm i -D playwright-core && npx playwright-core install chromium
export DEMO_PW=...   # backend/src/test/resources/application-demo.properties içindeki demo.password
BASE_URL=http://localhost:8080 node app/tests/kabul/kabul.cjs
```

Senaryo 14, `8000` portunu dinleyen süreci durdurur; senaryo 15 servisi `app/moderation` içinden yeniden başlatır.
Testler demo veritabanına tweet, kullanıcı ve düzeltme ekler; MSSQL'e bağlı backend ile çalıştırmayın.
