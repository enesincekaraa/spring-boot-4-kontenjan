# Kontenjan · Spring Boot 4 ile son koltuğu ayırmak

İki kişi aynı anda bir atölyenin son koltuğuna başvurursa ne olur? Bu repoda küçük bir kayıt API’siyle sorunun peşinden gidiyorum. Bir isteği HTTP girişinden PostgreSQL işlemine kadar takip ediyor, sonucu eşzamanlı bir testle doğruluyorum.

**[17 sayfalık Türkçe rehberi aç](docs/Spring_Boot_4_Kontenjan.pdf)**

Rehberi Dan Vega’nın 18 bölümlük *Spring Boot 4 Crash Course* eğitimine eşlik etmesi için yazdım. Orijinal kurstaki konferans uygulamasının adı VegaCon. Kontenjan bu çalışma için tasarlanan atölye kayıt örneği. PDF’in ikinci sayfasından hem videodaki bölüm başlangıçlarına hem ilgili anlatıma geçebilirsin. [Orijinal video](https://www.youtube.com/watch?v=ABEEqNEGc7w) · [Dan Vega’nın VegaCon reposu](https://github.com/danvega/vegacon)

## İlk kaydı aç

JDK 21 veya 25, Maven 3.9+, Docker ve Docker Compose v2 kullanıyorum. Betikler macOS, Linux veya WSL üzerinde Bash, OpenSSL, curl ve Python 3 ile çalışıyor. Uygulama ve veritabanı yalnızca yerel makineyi dinler.

Repo kökünde birinci terminali aç.

```bash
./scripts/baslat.sh
```

Betik ilk çalıştırmada yerel parolaları üretip `.env` dosyasına yazar. Sonraki açılışta aynı değerleri kullanır. Flyway bir ve dört koltuklu iki atölye oluşturur. Uygulama 8080, PostgreSQL 55432 portunu kullanır.

İkinci terminalde bir koltukluk atölyeyi oku, başvur, sonra aynı isteği tekrarla.

```bash
curl -s -H 'API-Version: 2' http://localhost:8080/api/atolyeler/1
./scripts/kayit-dene.sh 1 1
./scripts/kayit-dene.sh 1 1
curl -s -H 'API-Version: 2' http://localhost:8080/api/atolyeler/1
```

Yeni veritabanında ilk çağrıda bir boş koltuk görürsün. İlk kayıt `201 Created` ve `Location` üretir. Betik kaydı o adresten okur. İkinci başvuru `409 Conflict` döner. Son GET yanıtında `kalanKoltuk` sıfırdır. Kayıtlar sonraki açılışlarda korunur. Tekrarlanabilir, yalıtılmış senaryolar için testleri kullanabilirsin.

## Bir işlem neden iki SQL komutu içerir?

Koltuk düşümünü koşullu bir UPDATE ile yapıyorum. Son satırı iki başvuru istediğinde PostgreSQL satır üzerindeki işlemleri sıralar ve koşulu güncel değerle tekrar değerlendirir.

```sql
UPDATE atolye SET kalan_koltuk = kalan_koltuk - :adet
WHERE id = :id AND kalan_koltuk >= :adet
```

Bir satır etkilendiyse aynı transaction içinde kayıt eklenir. Atölye bazında aynı katılımcıyı ikinci kez eklemek UNIQUE kısıtına takılır. Transaction geri alındığında ilk komutun koltuk düşümü de geri alınır. [KayitServisi](src/main/java/com/enesincekara/kontenjan/kayit/KayitServisi.java) · [Tablo kısıtları](src/main/resources/db/migration/V1__sema.sql)

## API’yi incele

| İstek | Davranış |
| --- | --- |
| `GET /api/atolyeler/1` | Herkese açık. Varsayılan v1 yanıtı kimliği ve başlığı içerir. |
| `GET /api/atolyeler/1` ve `API-Version: 2` | Yanıta `kalanKoltuk` eklenir. |
| `GET /api/oturum/csrf` | Kimliği doğrulanmış katılımcı CSRF belirtecini alır. |
| `POST /api/atolyeler/1/kayitlar` | `{"adet":1}` ile kayıt açar. Katılımcı rolü, geçerli belirteç ve ilgili oturum çerezi gerekir. |
| `GET /api/kayitlar/{id}` | Kayıt sahibine sonucu, başka bir katılımcıya 404 döndürür. |
| `GET /actuator/health` | Uygulama sağlık durumunu döndürür. |

IntelliJ HTTP Client kullanıyorsan `KONTENJAN_PAROLA` değerini IDE’nin ortamına aktar. İstekleri dosyadaki sırayla çalıştır. [IntelliJ istekleri](kontenjan.http)

## Testleri çalıştır

```bash
mvn test
mvn -Dtest=KontenjanTest#sonKoltugaEszamanliIkiKisiBasvurur test
```

Docker açıkken testler Testcontainers JDBC sürücüsüyle ayrı bir PostgreSQL 17 başlatır. Docker kullanmadan çalıştırmak için bu üç ortam değişkenini **ayrı bir test veritabanına** göre ayarla.

| Değişken | Değer |
| --- | --- |
| `KONTENJAN_TEST_DB_URL` | Örneğin `jdbc:postgresql://localhost:5432/kontenjan_test` |
| `KONTENJAN_TEST_DB_USER` | Test şemasında tablo oluşturabilen kullanıcı |
| `KONTENJAN_TEST_DB_PASSWORD` | Test kullanıcısının parolası |

Dokuz test sürümleme, erişim, CSRF, alan doğrulaması, kaynak sahipliği, transaction geri alma ve son koltuk yarışını kapsıyor. Yarış testinde iki durum kodunun yanında gerçek satır sayısını ve kalan koltuğu da kontrol ediyorum. [Testleri oku](src/test/java/com/enesincekara/kontenjan/KontenjanTest.java)

## Rehberdeki deneyler

| PDF sayfaları | Konu | Nerede denenir? |
| --- | --- | --- |
| 3–5 | İlk istek, modüler starter’lar, Flyway ve Data JDBC | Çalışan Kontenjan API’si ve SQL |
| 6–9 | JTE, güvenlik, doğrulama, eşzamanlılık ve test | JTE rehberdeki şablon alıştırması. Kayıt akışı ve testler repoda. |
| 10–13 | Yapılandırma, null güvenliği, HTTP retry, virtual thread ve sürümleme | Yapılandırma ve iki API sürümü repoda. HTTP istemcisi ve süre deneyi rehberde. |
| 14–16 | Spring AI, OpenTelemetry, Grafana ve iki AOT yaklaşımı | Health ucu repoda. Araç tasarımı, izleme ve AOT ölçümü rehberde. |

Uygulamayı kapatmak için ilk terminalde `Ctrl+C`, PostgreSQL’i durdurmak için `docker compose stop` kullanabilirsin.

Türkçe anlatım ve örnek uygulama · Enes Incekara
