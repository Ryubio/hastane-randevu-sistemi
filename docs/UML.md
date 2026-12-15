# UML Diyagramları

Diyagramlar Mermaid ile yazılmıştır; GitHub bu dosyayı açtığında diyagramları otomatik çizer.
Use-Case ve Sequence diyagramlarının standart UML gösterimli PlantUML sürümleri
[`docs/diagrams/`](diagrams/) klasöründedir (https://www.plantuml.com/plantuml ile çizilebilir).

Tüm sınıf, tablo ve metot adları kaynak koddaki adlarla birebir aynıdır.

---

## 1. Use-Case Diyagramı

Üç aktör vardır: **Hasta**, **Doktor**, **Personel**. Ortak kullanım durumları (giriş, profil, şifre) tüm
aktörlere; diğerleri rol bazlı yetkilendirmeyle yalnızca ilgili aktöre açıktır.

```mermaid
flowchart LR
    H([👤 Hasta])
    D([👤 Doktor])
    P([👤 Personel])

    subgraph ORTAK["Ortak kullanım durumları"]
        direction TB
        UC0((Giriş yap / Çıkış))
        UC1((Profil görüntüle,<br/>iletişim bilgisi güncelle))
        UC2((Şifre değiştir))
        UC3((Bildirimleri görüntüle))
    end

    subgraph HASTA["Hasta işlemleri"]
        direction TB
        UH1((Kayıt ol))
        UH2((Doktor ara<br/>ad / soyad / branş))
        UH3((Randevu al))
        UH3a((Doktorun uygun<br/>saatlerini görüntüle))
        UH4((Aktif randevuları listele,<br/>detay görüntüle))
        UH5((Randevu iptal et))
        UH6((Randevu saatini güncelle))
        UH7((Geçmiş randevular<br/>ve durumları))
    end

    subgraph DOKTOR["Doktor işlemleri"]
        direction TB
        UD1((Günlük / haftalık takvim))
        UD2((Durum güncelle<br/>Geldi / Gelmedi / Tamamlandı / İptal))
        UD3((Muayene notu gir))
        UD4((Branş, poliklinik ve<br/>çalışma saatlerini görüntüle))
        UD5((Çalışma gün ve<br/>saatlerini belirle))
    end

    subgraph PERSONEL["Personel işlemleri"]
        direction TB
        UP1((Hasta kayıtları CRUD<br/>ve arama))
        UP2((Doktor kayıtları CRUD<br/>ve arama))
        UP3((Branş / poliklinik tanımla))
        UP4((Doktor çalışma<br/>takvimlerini tanımla))
        UP5((Randevuları listele<br/>tarih / doktor / hasta / durum))
        UP6((Hasta adına randevu oluştur))
        UP10((Randevu iptal / saat güncelle /<br/>Geldi-Gelmedi işaretle))
        UP7((Çalışma saatleri ve<br/>randevu yoğunluğu))
        UP8((Sistem ayarları))
        UP9((Sistem kayıtları))
    end

    H --> ORTAK
    D --> ORTAK
    P --> ORTAK
    H --> HASTA
    D --> DOKTOR
    P --> PERSONEL

    UH3 -. "&lt;&lt;include&gt;&gt;" .-> UH3a
    UH6 -. "&lt;&lt;include&gt;&gt;" .-> UH3a
    UD3 -. "&lt;&lt;extend&gt;&gt;" .-> UD2
    UP6 -. "&lt;&lt;include&gt;&gt;" .-> UH3a
```

| Aktör | Kullanım durumları |
|---|---|
| Hasta | Kayıt ol, giriş, profil/iletişim güncelle, şifre değiştir, doktor ara, randevu al, aktif randevular ve detay, iptal, saat güncelle, geçmiş randevular, bildirimler |
| Doktor | Giriş, günlük/haftalık takvim, kendi randevuları ve ilgili hasta bilgisi, durum güncelle (Geldi/Gelmedi/Tamamlandı/İptal), muayene notu, branş/poliklinik/çalışma saatlerini görüntüle ve belirle, bildirimler |
| Personel | Hasta CRUD + arama, doktor CRUD + arama, branş/poliklinik, çalışma takvimleri, randevu listeleme (tarih aralığı/doktor/hasta/durum), hasta adına randevu, iptal/saat güncelle/Geldi/Gelmedi, yoğunluk raporu, ayarlar, sistem kayıtları |

---

## 2. ER Diyagramı

```mermaid
erDiagram
    users ||--o| patients : "1-1 (role=PATIENT)"
    users ||--o| doctors : "1-1 (role=DOCTOR)"
    users ||--o| staff : "1-1 (role=STAFF)"
    branches ||--o{ polyclinics : "içerir"
    branches ||--o{ doctors : "branşı"
    polyclinics |o--o{ doctors : "çalıştığı"
    doctors ||--o{ working_hours : "çalışma saatleri"
    patients ||--o{ appointments : "alır"
    doctors ||--o{ appointments : "verir"
    users ||--o{ notifications : "alır"
    appointments |o--o{ audit_log : "olay kaydı"
    users |o--o{ audit_log : "işlemi yapan"

    users {
        INTEGER id PK
        TEXT username UK
        TEXT password_hash
        TEXT role "PATIENT|DOCTOR|STAFF"
        TEXT first_name
        TEXT last_name
        TEXT email UK
        TEXT phone
        INTEGER active
        TEXT created_at
    }
    patients {
        INTEGER user_id PK, FK
        TEXT patient_no UK
        TEXT birth_date
        TEXT gender
        TEXT address
    }
    staff {
        INTEGER user_id PK, FK
        TEXT department
    }
    branches {
        INTEGER id PK
        TEXT name UK
        INTEGER slot_minutes "null = varsayılan"
    }
    polyclinics {
        INTEGER id PK
        TEXT name
        INTEGER branch_id FK
        TEXT location
    }
    doctors {
        INTEGER user_id PK, FK
        INTEGER branch_id FK
        INTEGER polyclinic_id FK
        TEXT title
        INTEGER slot_minutes "null = branş"
    }
    working_hours {
        INTEGER id PK
        INTEGER doctor_id FK
        INTEGER day_of_week "1=Pzt..7=Paz"
        TEXT start_time "HH:mm"
        TEXT end_time "HH:mm"
    }
    appointments {
        INTEGER id PK
        INTEGER patient_id FK
        INTEGER doctor_id FK
        TEXT appt_date "yyyy-MM-dd"
        TEXT start_time
        TEXT end_time
        TEXT status "SCHEDULED|ARRIVED|COMPLETED|NO_SHOW|CANCELLED"
        TEXT note
        TEXT created_at
        TEXT updated_at
    }
    notifications {
        INTEGER id PK
        INTEGER user_id FK
        TEXT message
        INTEGER is_read
        TEXT created_at
    }
    audit_log {
        INTEGER id PK
        INTEGER appointment_id
        TEXT event_type
        INTEGER actor_user_id
        TEXT description
        TEXT created_at
    }
    settings {
        TEXT key PK
        TEXT value
    }
```

**Kısıtlar:** `CHECK (start_time < end_time)`, `CHECK (role IN ...)`, `CHECK (status IN ...)`,
`UNIQUE (name, branch_id)` (poliklinik), `slot_minutes BETWEEN 5 AND 120`, `PRAGMA foreign_keys = ON`.
Randevu çakışma, çalışma saati ve durum kuralları servis katmanında transaction içinde denetlenir.

---

## 3. Class Diagram

Projedeki **abstract class**'lar (`User`, `AppointmentState`, `AbstractRepository`,
`AbstractUserRepository`, `RefreshablePanel`) ve bunlarla ilişkili sınıflar:

```mermaid
classDiagram
    direction TB

    class Entity {
        <<interface>>
        +getId() Integer
        +setId(Integer)
    }

    class User {
        <<abstract>>
        -Integer id
        -String username
        -String passwordHash
        -String firstName
        -String lastName
        -String email
        -String phone
        -boolean active
        +getRole()* Role
        +getDisplayName()* String
        +getProfileSummary()* String
        +getFullName() String
        +canLogin() boolean
        +hasRole(Role) boolean
    }
    class Patient {
        -String patientNo
        -LocalDate birthDate
        -String gender
        -String address
    }
    class Doctor {
        -Integer branchId
        -Integer polyclinicId
        -String title
        -Integer slotMinutes
    }
    class Staff {
        -String department
    }
    Entity <|.. User
    User <|-- Patient
    User <|-- Doctor
    User <|-- Staff

    class UserFactory {
        <<Factory>>
        -Map CREATORS
        +create(Role)$ User
        +create(Role, String, String, String, String, String)$ User
    }
    UserFactory ..> User : oluşturur

    class Appointment {
        <<State Context>>
        -AppointmentState state
        -LocalDate date
        -LocalTime startTime
        -LocalTime endTime
        -String note
        +markArrived(LocalDateTime)
        +markNoShow(LocalDateTime)
        +complete(LocalDateTime)
        +cancel(LocalDateTime)
        +reschedule(LocalDate, LocalTime, LocalTime, LocalDateTime)
        +allowedActions(LocalDateTime) Set
        +changeState(AppointmentState)
        +getStatus() AppointmentStatus
    }
    class AppointmentState {
        <<abstract>>
        +getStatus()* AppointmentStatus
        +occupiesSlot() boolean
        +allowedActions(Appointment, LocalDateTime) Set
        +markArrived(Appointment, LocalDateTime)
        +markNoShow(Appointment, LocalDateTime)
        +complete(Appointment, LocalDateTime)
        +cancel(Appointment, LocalDateTime)
        +reschedule(Appointment, LocalDate, LocalTime, LocalTime, LocalDateTime)
        #illegal(AppointmentAction) IllegalStateTransitionException
    }
    class ScheduledState
    class ArrivedState
    class CompletedState
    class NoShowState
    class CancelledState
    class AppointmentStates {
        +of(AppointmentStatus)$ AppointmentState
    }
    Entity <|.. Appointment
    Appointment o-- AppointmentState : state
    AppointmentState <|-- ScheduledState
    AppointmentState <|-- ArrivedState
    AppointmentState <|-- CompletedState
    AppointmentState <|-- NoShowState
    AppointmentState <|-- CancelledState
    AppointmentStates ..> AppointmentState

    class AbstractRepository~T~ {
        <<abstract>>
        #baseSelect()* String
        #idColumn()* String
        #deleteSql()* String
        #mapRow(ResultSet)* T
        #insert(T)* int
        #update(T)*
        #beforeSave(T)
        +save(T) T
        +findById(int) Optional~T~
        +findAll() List~T~
        +delete(int)
    }
    class AbstractUserRepository~T~ {
        <<abstract>>
        #role()* Role
        #insertDetails(T)*
        #updateDetails(T)*
        #mapDetails(T, ResultSet)*
    }
    class PatientRepository
    class DoctorRepository
    class StaffRepository
    class AppointmentRepository
    class BranchRepository
    class PolyclinicRepository
    class WorkingHourRepository
    class NotificationRepository
    AbstractRepository <|-- AbstractUserRepository
    AbstractUserRepository <|-- PatientRepository
    AbstractUserRepository <|-- DoctorRepository
    AbstractUserRepository <|-- StaffRepository
    AbstractRepository <|-- AppointmentRepository
    AbstractRepository <|-- BranchRepository
    AbstractRepository <|-- PolyclinicRepository
    AbstractRepository <|-- WorkingHourRepository
    AbstractRepository <|-- NotificationRepository
    AbstractUserRepository ..> UserFactory : mapRow

    class DatabaseManager {
        <<Singleton>>
        -DatabaseManager instance$
        -Connection connection
        +getInstance()$ DatabaseManager
        +getConnection() Connection
        +inTransaction(SqlWork)
    }
    AbstractRepository ..> DatabaseManager

    class SessionManager {
        <<Singleton>>
        -SessionManager INSTANCE$
        -User currentUser
        +getInstance()$ SessionManager
        +requireRole(Role...) User
    }
    SessionManager --> User : currentUser

    class AppointmentObserver {
        <<interface>>
        +onAppointmentEvent(AppointmentEvent)
    }
    class AppointmentEventPublisher {
        <<Subject>>
        -List~AppointmentObserver~ observers
        +subscribe(AppointmentObserver)
        +unsubscribe(AppointmentObserver)
        +publish(AppointmentEvent)
    }
    class NotificationObserver
    class AuditLogObserver
    class RefreshablePanel {
        <<abstract>>
        #AppContext ctx
        +refresh()*
        +listensAppointmentEvents() boolean
        +onAppointmentEvent(AppointmentEvent)
    }
    class DoctorCalendarPanel
    class StaffAppointmentsPanel
    class PatientAppointmentsPanel
    AppointmentEventPublisher o-- AppointmentObserver
    AppointmentObserver <|.. NotificationObserver
    AppointmentObserver <|.. AuditLogObserver
    AppointmentObserver <|.. RefreshablePanel
    RefreshablePanel <|-- DoctorCalendarPanel
    RefreshablePanel <|-- StaffAppointmentsPanel
    RefreshablePanel <|-- PatientAppointmentsPanel
    NotificationObserver --> NotificationRepository

    class SlotDurationStrategy {
        <<interface>>
        +durationMinutes(Doctor, Branch) int
        +mode() DurationMode
    }
    class FixedDurationStrategy
    class BranchBasedDurationStrategy
    class DoctorBasedDurationStrategy
    SlotDurationStrategy <|.. FixedDurationStrategy
    SlotDurationStrategy <|.. BranchBasedDurationStrategy
    SlotDurationStrategy <|.. DoctorBasedDurationStrategy
    DoctorBasedDurationStrategy --> BranchBasedDurationStrategy : fallback

    class AppointmentService {
        +book(int, int, LocalDate, LocalTime) Appointment
        +reschedule(int, LocalDate, LocalTime) Appointment
        +cancel(int) Appointment
        +markArrived(int) Appointment
        +markNoShow(int) Appointment
        +complete(int, String) Appointment
    }
    class ScheduleService {
        +availableSlots(int, LocalDate, Integer) List~TimeSlot~
        +slotMinutes(Doctor) int
        +saveWorkingHour(WorkingHour) WorkingHour
    }
    class SettingsService {
        +currentStrategy() SlotDurationStrategy
    }
    AppointmentService --> AppointmentRepository
    AppointmentService --> AppointmentEventPublisher : publish
    AppointmentService --> ScheduleService
    AppointmentService ..> Appointment : durum geçişi
    ScheduleService --> SettingsService
    SettingsService ..> SlotDurationStrategy : üretir

    class DashboardFactory {
        <<Factory>>
        +create(Role, AppContext, JTabbedPane)$ List~Tab~
    }
    DashboardFactory ..> RefreshablePanel : oluşturur
```

### Randevu durum (State) geçişleri

```mermaid
stateDiagram-v2
    [*] --> SCHEDULED : book()
    SCHEDULED --> SCHEDULED : reschedule() [randevu saati gelmedi]
    SCHEDULED --> CANCELLED : cancel() [randevu saati gelmedi]
    SCHEDULED --> ARRIVED : markArrived() [saate ≤ 30 dk kala]
    SCHEDULED --> NO_SHOW : markNoShow() [randevu saati geldi]
    ARRIVED --> COMPLETED : complete()
    COMPLETED --> [*]
    NO_SHOW --> [*]
    CANCELLED --> [*]
```

---

## 4. Sequence Diagram — Hastanın randevu alması

```mermaid
sequenceDiagram
    actor H as Hasta
    participant UI as BookAppointmentPanel
    participant SS as ScheduleService
    participant ST as SlotDurationStrategy
    participant AS as AppointmentService
    participant SM as SessionManager
    participant AR as AppointmentRepository
    participant DB as DatabaseManager
    participant EP as AppointmentEventPublisher
    participant NO as NotificationObserver
    participant AO as AuditLogObserver
    participant DP as DoctorCalendarPanel / diğer açık paneller

    H->>UI: Branş, doktor ve tarih seçer
    UI->>SS: availableSlots(doctorId, date, null)
    SS->>ST: durationMinutes(doctor, branch)
    ST-->>SS: 20 dk
    SS->>AR: findActiveByDoctorAndDate(doctorId, date)
    AR-->>SS: dolu randevular
    SS-->>UI: List<TimeSlot> (yalnızca uygun saatler)
    H->>UI: Saat seçer, "Randevu Al"
    UI->>AS: book(patientId, doctorId, date, start)
    AS->>SM: requireRole(PATIENT, STAFF)
    SM-->>AS: oturumdaki Patient
    Note over AS: Hasta yalnızca kendisi için<br/>randevu alabilir
    AS->>DB: inTransaction(...)
    activate DB
    AS->>AS: validateSlot(): geçmiş tarih? çalışma saati?
    AS->>AR: doctorHasConflict(...) / patientHasConflict(...)
    AR-->>AS: false
    AS->>AR: save(appointment) [SCHEDULED]
    AR-->>AS: id
    deactivate DB
    AS->>EP: publish(AppointmentEvent CREATED)
    EP->>NO: onAppointmentEvent(e)
    NO->>NO: doktora bildirim kaydı
    EP->>AO: onAppointmentEvent(e)
    AO->>AO: audit_log kaydı
    EP->>DP: onAppointmentEvent(e)
    DP->>DP: refresh()
    AS-->>UI: Appointment
    UI-->>H: "Randevunuz oluşturuldu" mesajı
```

### Sequence Diagram — Doktorun muayeneyi tamamlaması (State)

```mermaid
sequenceDiagram
    actor D as Doktor
    participant UI as DoctorCalendarPanel
    participant AS as AppointmentService
    participant A as Appointment
    participant S as ArrivedState
    participant AR as AppointmentRepository
    participant EP as AppointmentEventPublisher

    D->>UI: Randevuyu seçer
    UI->>AS: allowedActions(a)
    AS->>A: allowedActions(now)
    A->>S: allowedActions(a, now)
    S-->>UI: {COMPLETE} → yalnızca "Tamamla" aktif
    D->>UI: "Muayeneyi Tamamla" + not
    UI->>AS: complete(id, note)
    AS->>AS: requireRole(DOCTOR) + randevu doktora mı ait?
    AS->>A: complete(now)
    A->>S: complete(a, now)
    S->>A: changeState(CompletedState)
    AS->>AR: save(a)
    AS->>EP: publish(STATUS_CHANGED "Geldi → Tamamlandı")
```
