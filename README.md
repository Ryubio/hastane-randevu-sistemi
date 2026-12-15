# Hastane Randevu Yönetim Sistemi (PRJ-3)

Kırklareli Üniversitesi • Mühendislik Fakültesi • Yazılım Mühendisliği Bölümü
**Yazılım Mimarisi ve Tasarımı — Dönem Projesi**

Hastaların branş ve doktor seçerek randevu oluşturabildiği; doktorların çalışma takvimlerini, randevularını ve
randevu durumlarını yönetebildiği; personelin hasta, doktor, branş, çalışma takvimi ve randevu kayıtlarını
yönettiği bir **Java masaüstü (Swing) uygulaması**. Veriler ilişkisel bir veritabanında (**SQLite**) kalıcı olarak
saklanır.

## Ekip Üyeleri

| Ad Soyad | Öğrenci No | GitHub |
|---|---|---|
| Hikmet Buğra Uzun | 1240505066 | [@Ryubio](https://github.com/Ryubio) |
| Çağan Bozkurt | 1240505062 | [@caganbozkrt](https://github.com/caganbozkrt) |
| Emre Düzcan | 1210505808 | [@Lykablyat](https://github.com/Lykablyat) |

---

## İçindekiler
1. [Amaç ve Kapsam](#1-amaç-ve-kapsam)
2. [Özellikler](#2-özellikler)
3. [Kullanıcı Rolleri ve Yetkiler](#3-kullanıcı-rolleri-ve-yetkiler)
4. [İş Kuralları](#4-iş-kuralları)
5. [Kullanılan Teknolojiler](#5-kullanılan-teknolojiler)
6. [Uygulama Mimarisi](#6-uygulama-mimarisi)
7. [Tasarım Desenleri](#7-tasarım-desenleri)
8. [Abstract Class'lar](#8-abstract-classlar)
9. [Veritabanı](#9-veritabanı)
10. [UML Diyagramları](#10-uml-diyagramları)
11. [Kurulum ve Çalıştırma](#11-kurulum-ve-çalıştırma)
12. [Örnek Hesaplar](#12-örnek-hesaplar)
13. [Testler](#13-testler)
14. [Proje Yapısı](#14-proje-yapısı)

---

## 1. Amaç ve Kapsam

**Amaç:** Hastane randevu sürecini dijitalleştirmek; çakışan veya çalışma saatleri dışındaki randevuları
engelleyerek hasta, doktor ve personel için tutarlı bir randevu takvimi sağlamak.

**Kapsam:**
- Hasta kaydı (kayıt ekranından veya personel tarafından), giriş, profil yönetimi
- Branş → doktor → tarih → **yalnızca seçilen doktorun uygun saatleri** ile randevu alma
- Randevu iptali, saat güncelleme, geçmiş randevular ve durumları
- Doktor günlük/haftalık takvimi, durum güncelleme (Planlandı, Geldi, Tamamlandı, Gelmedi, İptal), muayene notu
- Doktor çalışma günleri/saat aralıkları, branş ve poliklinik tanımları
- Personel için hasta/doktor CRUD, randevu filtreleme, çalışma saatleri ve randevu yoğunluğu raporu
- Randevu olaylarında otomatik bildirim ve sistem kaydı (audit log)
- Randevu süresi yönteminin (sabit / branş / doktor bazında) ayarlanabilmesi

## 2. Özellikler

### A. Hasta
- Giriş: kullanıcı adı, e-posta **veya** hasta numarası + şifre; giriş ekranından **kayıt olma**
- Profil ve iletişim bilgilerini (e-posta, telefon, adres) görüntüleme/güncelleme; şifre değiştirme
- Randevu alma: branş, doktor, tarih seçimi; ekranda yalnızca o doktorun **boş** saatleri listelenir
- Aktif randevuları listeleme, detay görüntüleme, **iptal** ve **saat güncelleme** (aynı doktorun uygun saatleri)
- Geçmiş randevular ve durumları (Tamamlandı, Gelmedi, İptal) + doktorun muayene notu
- Doktorları ad, soyad veya branşa göre arama ve aramadan doğrudan randevu almaya geçiş
- Bildirimler (randevu doktor/personel tarafından değiştirildiğinde)

### B. Doktor
- Günlük ve haftalık randevu takvimi (önceki/sonraki gün-hafta, bugün)
- Yalnızca kendi randevuları ve bu randevulara ait hasta bilgileri (telefon, doğum tarihi, cinsiyet)
- Randevu durumu güncelleme: **Geldi**, **Gelmedi**, **Muayeneyi Tamamla**, **İptal**
- Muayene notu ekleme/düzenleme (isteğe bağlı)
- Branş, poliklinik, randevu süresi ve çalışma saatlerini görüntüleme; çalışma gün/saat aralıklarını belirleme

### C. Personel
- Hasta kayıtları: oluşturma, düzenleme, silme, aktif/pasif yapma, randevu geçmişi; ad/soyad/hasta no ile arama
- Doktor kayıtları: oluşturma, düzenleme, silme, aktif/pasif; ad/soyad/branş ile arama
- Branş (randevu süresiyle) ve poliklinik tanımları
- Tüm doktorların çalışma takvimlerini tanımlama
- Randevuları **tarih aralığı, doktor, hasta ve durum** kriterlerine göre listeleme; detay, iptal, saat güncelleme,
  Geldi/Gelmedi işaretleme
- Hasta adına randevu oluşturma
- **Doktor yoğunluğu:** çalışma saatleri, haftalık saat, kapasite, randevu/tamamlanan/gelmedi/iptal sayıları, doluluk %
- Sistem ayarları (randevu süresi yöntemi, varsayılan süre, hasta başına aktif randevu sınırı)
- Sistem kayıtları (tüm randevu olaylarının audit log'u)

## 3. Kullanıcı Rolleri ve Yetkiler

Rol bazlı yetkilendirme **iki katmanda** uygulanır:
1. **Arayüz:** `DashboardFactory` her role yalnızca kendi sekmelerini üretir.
2. **Servis:** Her servis metodu `SessionManager.requireRole(...)` ve sahiplik kontrolü yapar; arayüz atlanmış olsa
   bile yetkisiz işlem `AuthorizationException` ile reddedilir.

| İşlem | Hasta | Doktor | Personel |
|---|:-:|:-:|:-:|
| Kendi profilini görüntüleme/güncelleme, şifre değiştirme | ✔ | ✔ | ✔ |
| Kayıt ol (giriş ekranı) | ✔ | – | – |
| Doktor arama | ✔ | – | ✔ |
| Randevu oluşturma | Yalnızca kendisi için | – | Herhangi bir hasta için |
| Randevu görüntüleme | Yalnızca kendi randevuları | Yalnızca kendisine ait randevular | Tümü |
| Hasta bilgisi görüntüleme | Yalnızca kendisi | Yalnızca randevusu olan hastalar | Tümü |
| Randevu iptali | Kendi randevusu | Kendi randevusu | Tümü |
| Randevu saat güncelleme | Kendi randevusu | – | Tümü |
| Geldi / Gelmedi işaretleme | – | Kendi randevusu | Tümü (hasta kabul) |
| Muayeneyi tamamlama, muayene notu | – | Kendi randevusu | – |
| Çalışma saatlerini belirleme | – | Yalnızca kendisi | Tüm doktorlar |
| Hasta / doktor CRUD, branş / poliklinik | – | – | ✔ |
| Randevu filtreleme, yoğunluk raporu, ayarlar, sistem kayıtları | – | – | ✔ |

## 4. İş Kuralları

Geçersiz veya çelişkili kayıtların oluşması aşağıdaki kurallarla engellenir (servis katmanı, transaction içinde):

- Aynı doktor için aynı tarih ve saat aralığında **çakışan randevu** oluşturulamaz (kısmi çakışmalar dahil).
- Doktorun **çalışma saatleri dışında** randevu oluşturulamaz; geçmiş tarih/saate randevu alınamaz.
- Hastanın aynı saatte başka bir aktif randevusu olamaz; aynı gün aynı doktordan ikinci planlı randevu alınamaz.
- Hasta başına aynı anda en fazla _N_ aktif randevu (Ayarlar, varsayılan 5).
- Randevu süresi seçili stratejiye göre belirlenir (sabit / branş bazında / doktor bazında).
- **Durum geçişleri (State):** yalnızca Planlandı randevu iptal edilebilir veya saati değiştirilebilir (saati gelmeden);
  "Geldi" saate en fazla 30 dk kala, "Gelmedi" saat geldikten sonra işaretlenebilir; "Tamamlandı" yalnızca "Geldi"
  durumundan; Tamamlandı/Gelmedi/İptal son durumlardır.
- İptal edilen randevunun saati **boşa çıkar** ve tekrar alınabilir; saat güncellemede eski saat boşalır.
- Çalışma saati aralıkları aynı gün içinde çakışamaz; **planlı randevuları dışarıda bırakan** çalışma saati
  değişikliği/silme işlemi reddedilir.
- Randevusu olan hasta/doktor silinemez (pasif yapılabilir); ileri tarihli randevusu olan doktor pasif yapılamaz.
- Branşa bağlı doktor/poliklinik varken branş silinemez; doktorun polikliniği kendi branşına ait olmalıdır.
- Girdi doğrulama: zorunlu alanlar, ad/soyad biçimi, e-posta, telefon (10-11 hane), benzersiz kullanıcı adı /
  e-posta / hasta no, şifre en az 6 karakter + harf ve rakam, doğum tarihi gelecekte olamaz.
- Şifreler tuzlanmış **SHA-256** özeti olarak saklanır; tüm SQL'ler `PreparedStatement` ile parametrelidir.

## 5. Kullanılan Teknolojiler

| Katman | Teknoloji |
|---|---|
| Dil | Java 17+ (Java 21 ile test edildi) |
| Arayüz | Java Swing (Nimbus görünümü) |
| Veritabanı | SQLite 3 (ilişkisel, dosya tabanlı: `data/hastane.db`) |
| Veri erişimi | JDBC + `org.xerial:sqlite-jdbc:3.41.2.2` |
| Derleme | Maven (`pom.xml`) **veya** bağımlılıksız `build.sh` / `run.bat` (sürücü `lib/` içinde) |
| Diyagramlar | Mermaid (GitHub'da otomatik çizilir), PlantUML |

## 6. Uygulama Mimarisi

Katmanlı mimari kullanılmıştır; her katman yalnızca bir alttaki katmana bağımlıdır:

```
┌──────────────────────────────────────────────────────────────┐
│ ui        LoginFrame, MainFrame, DashboardFactory, panels/*  │  Sunum (Swing)
├──────────────────────────────────────────────────────────────┤
│ service   AuthService, AppointmentService, ScheduleService,  │  İş kuralları,
│           PatientService, DoctorService, BranchService, ...  │  rol bazlı yetki
│           SessionManager (Singleton)                         │
├───────────────┬───────────────┬──────────────────────────────┤
│ state         │ strategy      │ observer                     │  Davranış desenleri
├───────────────┴───────────────┴──────────────────────────────┤
│ repository  AbstractRepository (Template Method) + 11 repo   │  Veri erişimi
├──────────────────────────────────────────────────────────────┤
│ db          DatabaseManager (Singleton), schema.sql, seeder  │  SQLite
└──────────────────────────────────────────────────────────────┘
  model: User (abstract), Patient, Doctor, Staff, Appointment, Branch, ...
  factory: UserFactory
```

- `AppContext` uygulamanın **composition root**'udur: repository, servis ve gözlemcileri bir kez oluşturup bağlar.
- Servisler `java.time.Clock` alır; böylece zaman kuralları testlerde sabit bir "şimdi" ile doğrulanabilir.

## 7. Tasarım Desenleri

Toplam **6 farklı desen** (4 zorunlu + 2 ek). Ayrıntılı açıklama, problem ve "desen olmasaydı" analizi:
**[docs/TASARIM_DESENLERI.md](docs/TASARIM_DESENLERI.md)**

| Desen | Amaç | Uygulandığı sınıflar |
|---|---|---|
| **Singleton** | Tek veritabanı bağlantısı ve transaction yönetimi; tek oturum | `DatabaseManager`, `SessionManager` |
| **Factory** | Role göre kullanıcı nesnesi ve role göre ekran üretimi | `UserFactory`, `DashboardFactory` |
| **Observer** | Randevu olaylarında bildirim, audit log ve açık ekranların yenilenmesi | `AppointmentEventPublisher`, `NotificationObserver`, `AuditLogObserver`, `RefreshablePanel` |
| **State** | Randevu durumuna göre değişen davranış ve geçiş kuralları | `AppointmentState`, `ScheduledState`, `ArrivedState`, `CompletedState`, `NoShowState`, `CancelledState`, `Appointment` |
| **Strategy** _(ek 1)_ | Randevu süresinin sabit / branş / doktor bazında hesaplanması | `SlotDurationStrategy`, `FixedDurationStrategy`, `BranchBasedDurationStrategy`, `DoctorBasedDurationStrategy` |
| **Template Method** _(ek 2)_ | Ortak CRUD algoritması, tabloya özgü adımlar alt sınıflarda | `AbstractRepository`, `AbstractUserRepository` ve somut repository'ler |

## 8. Abstract Class'lar

| Abstract class | Amacı | Alt sınıflar |
|---|---|---|
| `User` | Tüm kullanıcıların ortak kimlik/iletişim alanları; `getRole()`, `getDisplayName()` soyut | `Patient`, `Doctor`, `Staff` |
| `AppointmentState` | Randevu durumlarının ortak (varsayılan: yasak) geçiş davranışı | 5 durum sınıfı |
| `AbstractRepository<T>` | CRUD şablon metotları | 5 repository + `AbstractUserRepository` |
| `AbstractUserRepository<T>` | `users` + rol tablosu yazma/okuma | `PatientRepository`, `DoctorRepository`, `StaffRepository` |
| `RefreshablePanel` | Sekme tabanı, Observer olarak otomatik yenileme | Tüm sekme panelleri |

## 9. Veritabanı

- Şema: [`src/main/resources/schema.sql`](src/main/resources/schema.sql) — uygulama ilk açılışta tabloları oluşturur.
- Tablolar: `users`, `patients`, `doctors`, `staff`, `branches`, `polyclinics`, `working_hours`, `appointments`,
  `notifications`, `audit_log`, `settings`.
- Veritabanı dosyası varsayılan olarak `data/hastane.db`; `-Dhastane.db=/yol/dosya.db` ile değiştirilebilir.
- İlk açılışta veritabanı boşsa örnek veriler (`DataSeeder`) yüklenir. Uygulama kapatılıp açıldığında **tüm veriler
  korunur**. Sıfırdan başlamak için `data/hastane.db` dosyasını silmeniz yeterlidir.
- Türkçe karakterlerle büyük/küçük harf duyarsız arama için SQLite'a Türkçe `lower()/upper()` fonksiyonları kaydedilir.

ER diyagramı: [docs/UML.md#2-er-diyagramı](docs/UML.md#2-er-diyagramı)

## 10. UML Diyagramları

Tümü [**docs/UML.md**](docs/UML.md) içindedir (GitHub üzerinde doğrudan görüntülenir):
- **Use-Case Diagram** — 3 aktör ve gerçekleştirebildikleri işlemler (+ [PlantUML](docs/diagrams/use-case.puml))
- **ER Diagram** — tablolar, alanlar, PK/FK ve ilişkiler
- **Class Diagram** — 5 abstract class, alt sınıfları ve desen sınıfları
- **State Diagram** — randevu durum geçişleri
- **Sequence Diagram** — hastanın randevu alması (+ [PlantUML](docs/diagrams/sequence-randevu-alma.puml)) ve doktorun muayeneyi tamamlaması

## 11. Kurulum ve Çalıştırma

**Gereksinim:** JDK 17 veya üzeri (`java -version`). SQLite JDBC sürücüsü `lib/` klasöründe hazırdır; ayrı bir
veritabanı sunucusu kurmak gerekmez.

### Linux / macOS
```bash
git clone <depo-adresi>
cd hastane-randevu-sistemi
./run.sh          # derler (ilk seferde) ve çalıştırır
```
Yalnızca derlemek için `./build.sh`, testler için `./test.sh`.

### Windows
```bat
run.bat
```

### Maven ile
```bash
mvn compile exec:java                 # çalıştır
mvn package                           # target/hastane-randevu-sistemi-1.0.0-jar-with-dependencies.jar
java -jar target/hastane-randevu-sistemi-1.0.0-jar-with-dependencies.jar
```

### IntelliJ IDEA
`pom.xml` dosyasını proje olarak açın ve `com.hastane.Main` sınıfını çalıştırın.

### Yapılandırma
| Ayar | Nasıl |
|---|---|
| Veritabanı dosyası | `java -Dhastane.db=/yol/hastane.db ...` (varsayılan `data/hastane.db`) |
| Randevu süresi yöntemi, varsayılan süre, aktif randevu sınırı | Personel → **Ayarlar** sekmesi |
| Branş / doktor bazlı randevu süresi | Personel → **Branş & Poliklinik** / **Doktorlar** formları |

## 12. Örnek Hesaplar

İlk açılışta yüklenir:

| Rol | Kullanıcı adı | Şifre |
|---|---|---|
| Personel | `personel` | `Personel123` |
| Doktor | `dr.ayse` (Kardiyoloji), `dr.mehmet`, `dr.zeynep` (Dahiliye), `dr.can` (Göz), `dr.selin` (Ortopedi), `dr.burak` (KBB), `dr.deniz` (Çocuk) | `Doktor123` |
| Hasta | `hasta` veya hasta no `P100001` (ayrıca `fatma.yildiz`, `ali.kurt`, `merve.tas`) | `Hasta123` |

## 13. Testler

`./test.sh` iş kurallarını, rol bazlı yetkileri ve desenleri geçici bir veritabanı ve sabit saatle (`Clock.fixed`)
doğrulayan **41 otomatik test** çalıştırır (harici test kütüphanesi gerekmez):
çakışan randevu, çalışma saati dışı, geçmiş tarih, başkası adına randevu, durum geçişleri (State), iptal sonrası saatin
boşalması, Observer bildirim/audit kaydı, Strategy süre seçimi, Factory, çalışma saati değişikliğinin mevcut randevuları
koruması, Türkçe arama ve uygulama yeniden açıldığında verinin korunması.

```text
41 test geçti, 0 test başarısız.
```

## 14. Proje Yapısı

```
hastane-randevu-sistemi/
├── README.md
├── pom.xml, build.sh, run.sh, run.bat, test.sh
├── lib/sqlite-jdbc-3.41.2.2.jar
├── docs/
│   ├── UML.md                    Use-Case, ER, Class, State, Sequence
│   ├── TASARIM_DESENLERI.md      Desenlerin amaç / sınıf / ilişki açıklamaları
│   └── diagrams/*.puml           PlantUML kaynakları
└── src/
    ├── main/java/com/hastane/
    │   ├── Main.java, AppContext.java
    │   ├── db/          DatabaseManager (Singleton), DataSeeder
    │   ├── model/       User (abstract), Patient, Doctor, Staff, Appointment, Branch, ...
    │   ├── factory/     UserFactory (Factory)
    │   ├── state/       AppointmentState (abstract) + 5 durum (State)
    │   ├── observer/    AppointmentEventPublisher + gözlemciler (Observer)
    │   ├── strategy/    SlotDurationStrategy + 3 strateji (Strategy)
    │   ├── repository/  AbstractRepository (Template Method) + repository'ler
    │   ├── service/     İş kuralları ve yetkilendirme
    │   └── ui/          Swing ekranları, DashboardFactory, panels/
    ├── main/resources/schema.sql
    └── test/java/com/hastane/BusinessRulesTest.java
```
