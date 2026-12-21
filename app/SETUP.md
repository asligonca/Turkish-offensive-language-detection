# Kurulum

Bu belge uygulamayı sıfırdan bir makinede çalıştırmak için gereken her adımı anlatır.
Kısa özet ve ekran görüntüleri için [`README.md`](README.md).

```bash
git clone https://github.com/asligonca/Turkish-offensive-language-detection.git
cd Turkish-offensive-language-detection/app
```

Aşağıdaki bütün komutlar ve yollar `app/` klasörüne göredir.

## 1. Gereksinimler

| Araç | Sürüm | Not |
|---|---|---|
| Java (JDK) | 17 | Maven ayrıca gerekmez, `backend/mvnw` kendi Maven'ını indirir. |
| Python | 3.12 | Moderasyon servisi için. |
| SQL Server | 2019 veya üstü | Docker ile en kolayı. Yalnızca arayüzü denemek için gerekmez (bkz. [5. MSSQL olmadan demo](#5-mssql-olmadan-demo)). |
| Docker | herhangi | SQL Server'ı container olarak çalıştırmak için (isteğe bağlı). |
| `sqlcmd` | herhangi | `backend/db/` script'lerini çalıştırmak için (isteğe bağlı). |

## 2. Veritabanı (MSSQL)

Backend `localhost:1433` üzerindeki `TwitterDB` veritabanına `sa` kullanıcısıyla bağlanır.
Ayarlar: `backend/src/main/resources/application.properties` (`spring.datasource.*`).

Önce bir şifre belirleyin; backend de aynı `DB_PASSWORD` değişkenini okur:

```bash
export DB_PASSWORD='kendi-guclu-sifreniz'
```

SQL Server'ı Docker ile başlatın:

```bash
docker run -d --name twitter-mssql -p 1433:1433 \
  -e ACCEPT_EULA=Y -e MSSQL_SA_PASSWORD="$DB_PASSWORD" \
  mcr.microsoft.com/mssql/server:2022-latest
```

Veritabanını oluşturun:

```bash
sqlcmd -S localhost,1433 -U sa -P "$DB_PASSWORD" -C -Q "CREATE DATABASE TwitterDB"
```

Tablolar backend ilk açıldığında Hibernate tarafından oluşturulur (`spring.jpa.hibernate.ddl-auto=update`).

Bir kullanıcıyı admin yapmak için önce uygulamadan kayıt olun, sonra `backend/db/migration.sql` içindeki
`@adminUsername` değerini kendi kullanıcı adınızla değiştirip çalıştırın:

```bash
sqlcmd -S localhost,1433 -U sa -P "$DB_PASSWORD" -C -i backend/db/migration.sql
```

`backend/db/temizle.sql`, admin kullanıcılar dışındaki **tüm veriyi siler** (tweet'ler, mesajlar, takipler, şikayetler,
diğer kullanıcılar). Geri alınamaz; çalıştırmadan önce yedek alın.

## 3. Moderasyon servisi (Python, port 8000)

### Model ağırlığı

Model dosyaları `moderation/model/` altındadır. `model.safetensors` (~440 MB) git'e girmez; ayrıca indirilmelidir:

1. Drive'daki model klasöründen `model.safetensors` dosyasını indirin.
2. `moderation/model/model.safetensors` olarak kaydedin.

Klasörde şu dosyalar olmalı: `config.json`, `egitim_bilgisi.json`, `model.safetensors`, `tokenizer.json`, `tokenizer_config.json`.

### Ortam ve çalıştırma

```bash
cd moderation
python3 -m venv .venv
.venv/bin/pip install -r requirements.txt
.venv/bin/uvicorn app:app --port 8000
```

Kontrol:

```bash
curl localhost:8000/health
# {"status":"ok","model":"electra_agirliksiz","device":"mps",...}
```

`device` Apple Silicon'da `mps`, NVIDIA GPU'da `cuda`, diğerlerinde `cpu` olur. `DEVICE=cpu` ile zorlanabilir.
Diğer ortam değişkenleri (`MODEL_DIR`, `MAX_LEN`) `moderation/app.py` başında.

Servis kapalıysa uygulama yine çalışır: tweet'ler sınıfsız yayınlanır ve inceleme kuyruğuna girer.
Admin panelindeki "Sınıfsızları etiketle" düğmesi bunları servis açılınca sınıflandırır.

## 4. Backend (Spring Boot, port 8080)

Backend `backend/` klasöründen çalıştırılmalıdır. Yüklenen medya çalışma klasörüne göre `backend/uploads/` altına yazılır.

```bash
cd backend
export GOOGLE_CLIENT_ID=...
export GOOGLE_CLIENT_SECRET=...
export DB_PASSWORD=...   # 2. adımda belirlediğiniz şifre
./mvnw spring-boot:run
```

`GOOGLE_CLIENT_ID` ve `GOOGLE_CLIENT_SECRET`, "Google ile giriş" için Google Cloud Console'dan alınan OAuth bilgileridir.
Yönlendirme adresi: `http://localhost:8080/login/oauth2/code/google`. E-posta ve şifreyle giriş bunlar olmadan da çalışır,
ama değişkenler tanımsızsa uygulama açılmaz; Google girişi kullanılmayacaksa herhangi bir değer verin.

Açılınca: http://localhost:8080/landing.html

Frontend `frontend/` klasöründedir. Maven derlerken içeriğini jar içine `static/` olarak kopyalar.
`frontend/` içinde yapılan değişiklikler backend yeniden başlatılınca yansır.

### Moderasyon ayarları

`application.properties` içindeki `moderation.*` anahtarları:

| Anahtar | Varsayılan | Anlamı |
|---|---|---|
| `moderation.enabled` | `true` | `false` ise model hiç çağrılmaz. |
| `moderation.url` | `http://localhost:8000` | Moderasyon servisinin adresi. |
| `moderation.timeout-ms` | `3000` | Servis bu sürede yanıt vermezse tweet sınıfsız yayınlanır. |
| `moderation.explain-timeout-ms` | `120000` | "Neden bu sonuç?" (SHAP) açıklaması için bekleme süresi. |
| `moderation.threshold.min-confidence` | `0.53` | Bu güvenin altında otomatik işlem yapılmaz. |
| `moderation.threshold.hold` | `0.85` | Tehdit bu güvenin üstündeyse admin onayına kadar gizlenir. |
| `moderation.strike.limit` | `3` | Admin bu kadar tweet kaldırınca kullanıcı kısıtlanır. |
| `moderation.strike.restriction-hours` | `24` | Kısıtlama süresi. |

Eşikler etiketi değiştirmez; yalnızca uygulamanın tepkisini belirler. Gerekçesi `moderation/README.md` içinde.

## 5. MSSQL olmadan demo

`demo` profili H2 bellek-içi veritabanı ve örnek veriyle açılır (kullanıcılar, etiketli tweet'ler, DM isteği, şikayet).
Kapatınca veri silinir. Moderasyon servisi açık olmalıdır.

```bash
cd backend
./mvnw -q test-compile dependency:build-classpath -Dmdep.includeScope=test -Dmdep.outputFile=target/cp.txt
java -cp "target/classes:target/test-classes:$(cat target/cp.txt)" \
  org.example.twittermedia.TwitterMediaApplication --spring.profiles.active=demo
```

Demo hesapları ve şifresi `backend/src/test/resources/application-demo.properties` içinde:
`admin@demo.local` (admin), `ayse@demo.local`, `can@demo.local`.

## 6. Testler

```bash
cd backend
./mvnw test
```

Moderasyon servisine bağlı testler (`ModerationFlowIntegrationTest`, `ModerationClientLiveTest`) servis kapalıysa atlanır.

## Sorun giderme

| Belirti | Neden |
|---|---|
| Backend açılırken `Login timeout expired` / bağlantı hatası | SQL Server kapalı ya da `TwitterDB` yok. Docker container'ının çalıştığını kontrol edin. |
| Backend açılırken `GOOGLE_CLIENT_ID` çözülemiyor | Ortam değişkenleri tanımlı değil (bkz. 4. adım). |
| Tweet'lerde sınıf rozeti yok | Moderasyon servisi kapalı ya da `moderation.url` yanlış. `curl localhost:8000/health` ile bakın. |
| Moderasyon servisi `model.safetensors` bulamıyor | Model ağırlığı indirilmemiş (bkz. 3. adım). |
| Yüklenen görseller açılmıyor | Backend `backend/` dışından başlatılmış; `uploads/` yanlış klasörde aranıyor. |
