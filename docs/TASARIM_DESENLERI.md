# Tasarım Desenleri

Projede **6 farklı tasarım deseni** uygulanmıştır: 4 zorunlu (Singleton, Factory, Observer, State) ve
ekip tarafından seçilen 2 ek desen (Strategy, Template Method). Her desen gerçek bir problemi çözmek için
kullanılmıştır; aşağıda amacı, uygulandığı sınıflar, ilişkiler ve desen kullanılmasaydı ortaya çıkacak sorun açıklanmıştır.

| # | Desen | Tür | Sınıflar |
|---|---|---|---|
| 1 | Singleton | Zorunlu | `db.DatabaseManager`, `service.SessionManager` |
| 2 | Factory | Zorunlu | `factory.UserFactory`, `ui.DashboardFactory` |
| 3 | Observer | Zorunlu | `observer.AppointmentEventPublisher`, `AppointmentObserver`, `NotificationObserver`, `AuditLogObserver`, `ui.RefreshablePanel` |
| 4 | State | Zorunlu | `state.AppointmentState` + `ScheduledState`, `ArrivedState`, `CompletedState`, `NoShowState`, `CancelledState`; context: `model.Appointment` |
| 5 | Strategy | Ek desen 1 | `strategy.SlotDurationStrategy` + `FixedDurationStrategy`, `BranchBasedDurationStrategy`, `DoctorBasedDurationStrategy` |
| 6 | Template Method | Ek desen 2 | `repository.AbstractRepository`, `AbstractUserRepository` ve tüm somut repository'ler |

---

## 1. Singleton

**Problem:** SQLite tek dosyalı bir veritabanıdır. Her ekran/servis kendi bağlantısını açarsa dosya kilitlenmesi
(`SQLITE_BUSY`), şemanın defalarca kurulması ve bir işlemin yarısının başka bağlantıdan görülmesi gibi
tutarsızlıklar oluşur. Ayrıca "oturumdaki kullanıcı" uygulama genelinde tek olmalıdır.

**Uygulama:**
- `DatabaseManager` — `private` kurucu, `volatile` alan ve çift kontrollü kilitleme (double-checked locking) ile
  `getInstance()`. Bağlantıyı, şema kurulumunu, Türkçe `lower/upper` fonksiyonlarını ve iç içe çağrılabilen
  `inTransaction()` yönetimini tek noktada toplar. Tüm repository'ler bağlantıya yalnızca buradan ulaşır.
- `SessionManager` — eager (hemen oluşturulan) singleton. Giriş yapan kullanıcıyı tutar; servisler
  `requireRole(...)` ile rol bazlı yetki kontrolünü buradan yapar.

**Desen olmasaydı:** Kullanıcı nesnesi her servis/ekran metoduna parametre olarak taşınmak zorunda kalır,
farklı bağlantılardaki transaction'lar birbirini göremez ve kilitlenme hataları oluşurdu.

## 2. Factory

**Problem:** Kullanıcılar tek `users` tablosunda `role` sütunuyla tutulur. Bir satır okunduğunda hangi somut sınıfın
(`Patient`, `Doctor`, `Staff`) oluşturulacağına karar vermek gerekir. Benzer şekilde giriş sonrası her role farklı
ekranlar gösterilmelidir.

**Uygulama:**
- `UserFactory.create(Role)` — `EnumMap<Role, Supplier<User>>` kayıt tablosu ile nesne üretir.
  `UserRepository.findByLogin()` (giriş), `AbstractUserRepository.mapRow()` ve form ekranları (`PatientFormDialog`,
  `DoctorFormDialog`) bu fabrikayı kullanır. İstemciler yalnızca `User` soyutlamasını bilir.
- `DashboardFactory.create(Role, ...)` — role göre `RefreshablePanel` sekmelerini üretir. `MainFrame` rolü
  bilmeden sadece fabrikadan gelen sekmeleri yerleştirir; rol bazlı ekran kısıtlaması tek yerden yönetilir.

**Desen olmasaydı:** `new Patient()/new Doctor()` seçimi ve rol→ekran eşlemesi `if/switch` blokları halinde
giriş, listeleme ve ana pencere kodlarına dağılır; yeni bir rol eklemek bu yerlerin hepsini değiştirmeyi gerektirirdi.

## 3. Observer

**Problem:** Bir randevu oluşturulduğunda, iptal edildiğinde, saati değiştiğinde ya da durumu güncellendiğinde
birden fazla bileşenin haberdar olması gerekir: ilgili hasta/doktora bildirim, sistem kaydı (audit log) ve o an
açık olan ekranların (doktor takvimi, personel randevu listesi, hasta randevu listesi) yenilenmesi.

**Uygulama:**
- Subject: `AppointmentEventPublisher` (`subscribe`, `unsubscribe`, `publish`).
- Olay: `AppointmentEvent(type, appointment, actor, detail)`; türler `AppointmentEventType`.
- Gözlemciler: `NotificationObserver` (işlemi yapan dışındaki taraflara `notifications` kaydı),
  `AuditLogObserver` (`audit_log` kaydı), `RefreshablePanel` (açık sekmelerin `refresh()` edilmesi).
- `AppointmentService` her işlem sonunda yalnızca `publisher.publish(...)` çağırır. Gözlemciler `AppContext`'te ve
  `MainFrame`'de bağlanır; çıkışta UI gözlemcileri `unsubscribe` edilir.

**Desen olmasaydı:** `AppointmentService`; bildirim deposuna, audit log deposuna ve tüm Swing panellerine doğrudan
bağımlı olurdu (servis katmanının UI'ı bilmesi katman ihlalidir). Yeni bir tepki (ör. e-posta/SMS) eklemek servis
kodunu değiştirmeyi gerektirirdi.

## 4. State

**Problem:** Randevunun hangi işlemlere izin verdiği durumuna göre değişir:

| Durum | İzin verilen işlemler |
|---|---|
| Planlandı (`ScheduledState`) | İptal, saat güncelleme (saat gelmeden), Geldi (saate ≤30 dk kala), Gelmedi (saat geldikten sonra) |
| Geldi (`ArrivedState`) | Tamamla |
| Tamamlandı / Gelmedi / İptal | Hiçbiri (son durumlar). İptal edilen randevu saati meşgul etmez (`occupiesSlot() = false`) |

**Uygulama:** `AppointmentState` soyut sınıfı tüm işlemleri varsayılan olarak "bu durumda yapılamaz"
(`IllegalStateTransitionException`) şeklinde tanımlar; her alt sınıf yalnızca geçerli geçişleri override eder ve
`appointment.changeState(...)` ile bir sonraki duruma geçirir. `Appointment` (context) tüm davranışı mevcut state
nesnesine devreder. Arayüzdeki butonlar da `allowedActions()` sonucuna göre aktif/pasif olur.
Durum nesneleri durumsuz olduğundan `AppointmentStates` her durum için tek örneği paylaşır.

**Desen olmasaydı:** Servis içinde her işlem için `if (status == SCHEDULED) ... else if (status == ARRIVED) ...`
blokları çoğalır; aynı kural UI'da buton aktifliği için tekrar yazılır. Yeni bir durum (ör. "Ertelendi") eklemek tüm
bu blokları değiştirmeyi gerektirir (Açık/Kapalı ilkesi ihlali). Not: Desen yalnızca bir enum + switch ile taklit
edilmemiştir; her durum ayrı bir sınıftır.

## 5. Strategy (ek desen 1)

**Problem:** Yönergeye göre randevu süreleri "sabit olarak tanımlanabilir veya doktor/branş bazında
yapılandırılabilir". Personel bu yöntemi çalışma anında değiştirebilmelidir.

**Uygulama:** `SlotDurationStrategy` arayüzü ve üç somut strateji:
- `FixedDurationStrategy` — herkes için varsayılan süre,
- `BranchBasedDurationStrategy` — branş süresi, yoksa varsayılan,
- `DoctorBasedDurationStrategy` — doktor süresi, yoksa branş (BranchBased'e devreder), yoksa varsayılan.

`SettingsService.currentStrategy()` ayarlardaki `DurationMode`'a göre stratejiyi seçer; `ScheduleService`
(uygun saat hesabı, kapasite) ve `AppointmentService` (bitiş saati) yalnızca arayüzü kullanır.

**Desen olmasaydı:** Süre hesaplayan her yerde mod kontrolü yapan koşullu kod bulunur; yeni bir yöntem
(ör. ilk muayene/kontrol ayrımı) eklemek uygun saat, kapasite ve randevu oluşturma kodlarını değiştirmeyi gerektirirdi.

## 6. Template Method (ek desen 2)

**Problem:** Tüm tabloların CRUD akışı aynıdır: doğrula → transaction aç → kayıt yeniyse INSERT değilse UPDATE →
id ata; okuma tarafında da "SELECT + satırı nesneye çevir" tekrar eder. Kullanıcı türlerinde ek olarak
önce `users`, sonra role özgü tablo yazılmalıdır.

**Uygulama:**
- `AbstractRepository<T>` — `final` şablon metotlar: `save()`, `findById()`, `findAll()`, `delete()`.
  Değişen adımlar soyut: `baseSelect()`, `idColumn()`, `deleteSql()`, `mapRow()`, `insert()`, `update()`;
  kancalar: `beforeSave()`, `defaultOrderBy()`.
- `AbstractUserRepository<T extends User>` — `insert/update/mapRow` adımlarını yine şablon olarak tanımlar
  (ortak `users` satırı + `insertDetails/updateDetails/mapDetails` soyut adımları). `PatientRepository`,
  `DoctorRepository`, `StaffRepository` yalnızca kendi tablolarına özgü kısımları yazar.

**Desen olmasaydı:** Transaction, id atama ve satır okuma kodu 8 repository'de kopyalanır; bir hata (ör. rollback
eksikliği) her sınıfta ayrı ayrı düzeltilmek zorunda kalırdı.

---

## Abstract Class'lar

| Abstract class | Ortak davranış / özellik | Alt sınıflar |
|---|---|---|
| `model.User` | Kimlik bilgileri, iletişim, aktiflik; `getRole()`, `getDisplayName()`, `getProfileSummary()` soyut | `Patient`, `Doctor`, `Staff` |
| `state.AppointmentState` | Durum geçişlerinin varsayılan (yasak) davranışı, `allowedActions`, `occupiesSlot` | `ScheduledState`, `ArrivedState`, `CompletedState`, `NoShowState`, `CancelledState` |
| `repository.AbstractRepository<T>` | CRUD şablon metotları | `AbstractUserRepository`, `AppointmentRepository`, `BranchRepository`, `PolyclinicRepository`, `WorkingHourRepository`, `NotificationRepository` |
| `repository.AbstractUserRepository<T>` | `users` + rol tablosu yazma/okuma | `PatientRepository`, `DoctorRepository`, `StaffRepository` |
| `ui.RefreshablePanel` | Sekme tabanı + Observer olarak otomatik yenileme | Tüm sekme panelleri (`DoctorCalendarPanel`, `StaffAppointmentsPanel`, ...) |

İlişkiler [UML.md](UML.md#3-class-diagram) içindeki Class Diagram'da gösterilmiştir.
