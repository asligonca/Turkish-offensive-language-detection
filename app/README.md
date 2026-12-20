# Tweet Moderasyon

Twitter benzeri bir sosyal ağ. Her tweet, yanıt ve DM, gönderilmeden önce Türkçe saldırgan dil modelinden geçer.
Model içeriği 5 sınıfa ayırır ve uygulama her sınıfa farklı tepki verir.

| Sınıf | Uygulama ne yapar | Test F1 |
|---|---|---|
| Uygun | Doğrudan yayınlanır. | 0,93 |
| Hedefsiz küfür | Yayınlanır, akışta bulanık görünür. | 0,82 |
| Sövme (TCK 125) | Gönderim öncesi uyarı, Hakem yanıtı, admin incelemesi. | 0,84 |
| Tehdit (TCK 106) | Uyarı ve Hakem yanıtı. Olasılık %85 ve üstündeyse admin onaylayana kadar gizlenir. | 0,76 |
| Aşağılama (TCK 216) | Hakem yanıtı ve admin incelemesi. Model bu sınıfta zayıf olduğu için gönderim engellenmez. | 0,46 |

Model: `dbmdz/electra-base-turkish-cased-discriminator` ince ayarı. 17.255 tweetlik kilitli test setinde
macro-F1 0,759, "saldırgan mı, değil mi" sorusunda F1 0,895. Ayrıntı: [`moderation/README.md`](moderation/README.md).

Bu klasör, [Türkçe Saldırgan Dil Tespiti](../README.md) projesinin uygulamasıdır. Model eğitimi, veri ve deney sonuçları deponun kökündedir.

Kurulum ve çalıştırma: **[SETUP.md](SETUP.md)**.

## Ekranlar

### Tanıtım sayfası
Giriş yapmadan modeli deneme kutusu, beş sınıf ve test sonuçları.

![Tanıtım sayfası](docs/ekranlar/01-landing.png)

### Akış
Her tweetin altında modelin sınıf rozeti. TCK sınıflarına Hakem botu ilgili maddeyle yanıt verir.
Hedefsiz küfür bulanık gösterilir, tehdit admin onayına kadar akışta görünmez.

![Akış](docs/ekranlar/02-akis.png)

### Göndermeden önce uyarı
Hakaret içerebilecek bir tweet paylaşılmadan önce kullanıcı uyarılır. "Yine de paylaş" derse tweet yayınlanır
ve inceleme kuyruğuna girer.

![Gönderim öncesi uyarı](docs/ekranlar/03-uyari.png)

### Tweet analiz
Bir metni ya da x.com bağlantısını yapıştırıp beş sınıfın olasılıklarını görme. Geçmiş yalnızca kullanıcıya görünür.

![Tweet analiz](docs/ekranlar/04-analiz.png)

### Mesaj istekleri
Takip edilmeyen birinden gelen hakaretli DM, "Mesaj istekleri" kutusuna bulanık olarak düşer. Alıcı kabul eder ya da siler.

![Mesaj istekleri](docs/ekranlar/05-mesaj-istekleri.png)

### Admin: inceleme kuyruğu
TCK sınıfına giren, şikayet edilen ya da onay bekleyen tweet'ler. Admin onaylar, kaldırır ya da etiketi düzeltir.
Düzeltmeler yeniden eğitim için CSV olarak indirilebilir.

![İnceleme kuyruğu](docs/ekranlar/06-admin-kuyruk.png)

### Admin: toplu analiz
CSV ya da TXT dosyasındaki her satır modelden geçer, sonuç sınıf dağılımı ve tablo olarak gösterilir, CSV olarak indirilir.
Görüntüde `twt_only.csv` dosyasının ilk 10.000 satırı: 90 saniyede sınıflandırıldı, %45,3'ü TCK sınıflarından birine girdi.

![Toplu analiz](docs/ekranlar/07-toplu-analiz.png)

Ekran görüntüleri `demo` profiliyle alındı (bkz. [SETUP.md](SETUP.md#5-mssql-olmadan-demo)).

## Klasörler

| Klasör | İçerik |
|---|---|
| `backend/` | Spring Boot 4 (Java 17, Maven), MSSQL. REST uçları, oturum, moderasyon politikası. |
| `backend/db/` | Elle çalıştırılan SQL script'leri: `migration.sql` (admin kolonu), `temizle.sql` (admin dışındaki tüm veriyi siler). |
| `frontend/` | Düz HTML, CSS ve vanilla JS. Build adımı yok. Maven derlerken bu klasörü jar içine `static/` olarak kopyalar. |
| `moderation/` | Python moderasyon servisi (FastAPI). ELECTRA modeli `moderation/model/` altında. |
| `docs/ekranlar/` | Bu README'deki ekran görüntüleri. |
| `DESIGN.md` | Arayüzün görsel dili: renkler, tipografi, bileşenler. |

Model çıktısı hukuki değerlendirme ya da tavsiye değildir.
