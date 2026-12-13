package com.hastane;

import com.hastane.db.DatabaseManager;
import com.hastane.factory.UserFactory;
import com.hastane.model.Appointment;
import com.hastane.model.AppointmentStatus;
import com.hastane.model.Branch;
import com.hastane.model.Doctor;
import com.hastane.model.Patient;
import com.hastane.model.Role;
import com.hastane.model.TimeSlot;
import com.hastane.model.WorkingHour;
import com.hastane.service.AuthorizationException;
import com.hastane.service.ValidationException;
import com.hastane.state.IllegalStateTransitionException;
import com.hastane.strategy.DurationMode;

import java.io.File;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

/**
 * Bağımlılıksız (JUnit gerektirmeyen) iş kuralı testleri.
 * Çalıştırma: ./test.sh
 */
public class BusinessRulesTest {

    private static int passed = 0;
    private static int failed = 0;

    /** Testlerde "şimdi" sabit: Pazartesi 2030-01-07 08:00. */
    private static final ZoneId ZONE = ZoneId.systemDefault();
    private static final LocalDate MONDAY = LocalDate.of(2030, 1, 7);
    private static final Clock CLOCK = Clock.fixed(ZonedDateTime.of(MONDAY.atTime(8, 0), ZONE).toInstant(), ZONE);

    public static void main(String[] args) throws Exception {
        File db = File.createTempFile("hastane-test", ".db");
        db.deleteOnExit();
        System.setProperty(DatabaseManager.DB_PATH_PROPERTY, db.getAbsolutePath());
        DatabaseManager.reset();
        AppContext ctx = new AppContext(CLOCK);

        // ---- Hazırlık: personel olarak giriş, branş/doktor/hasta oluştur ----
        var staff = (com.hastane.model.Staff) UserFactory.create(Role.STAFF, "admin", "Test", "Personel", "a@a.com", "05320000000");
        staff.setPasswordHash(com.hastane.service.PasswordHasher.hash("Admin123"));
        ctx.staffRepo.save(staff);
        ctx.auth.login("admin", "Admin123");
        ctx.settings.update(DurationMode.DOCTOR, 20, 5);

        Branch b = ctx.branches.saveBranch(new Branch(null, "Kardiyoloji", 30));
        Doctor d = (Doctor) UserFactory.create(Role.DOCTOR, "doc", "Ayşe", "Yılmaz", "doc@h.com", "05321111111");
        d.setBranchId(b.getId());
        ctx.doctors.create(d, "Doktor123");
        ctx.schedule.saveWorkingHour(new WorkingHour(null, d.getId(), DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(12, 0)));

        Patient p1 = newPatient("hasta1", "Ali", "Kaya", "05551111111");
        ctx.patients.createByStaff(p1, "Hasta123");
        Patient p2 = newPatient("hasta2", "Veli", "Can", "05552222222");
        ctx.patients.createByStaff(p2, "Hasta123");

        // ---- Factory ----
        check("Factory rol için doğru sınıfı üretir", UserFactory.create(Role.DOCTOR) instanceof Doctor);
        check("Giriş sonrası kullanıcı tipi rol ile uyumlu",
                ctx.auth.login("hasta1", "Hasta123") instanceof Patient);
        expect("Hatalı şifre ile giriş reddedilir", ValidationException.class, () -> ctx.auth.login("hasta1", "yanlis1"));

        // ---- Strategy: süre doktor > branş > varsayılan ----
        check("Branş süresi kullanılır (30 dk)", ctx.schedule.slotMinutes(d) == 30);
        List<TimeSlot> slots = ctx.schedule.availableSlots(d.getId(), MONDAY, null);
        check("09-12 arası 30 dk ile 6 slot", slots.size() == 6);

        // ---- Randevu kuralları (hasta oturumu) ----
        Appointment a1 = ctx.appointments.book(p1.getId(), d.getId(), MONDAY, LocalTime.of(9, 0));
        check("Randevu Planlandı durumunda oluşur", a1.getStatus() == AppointmentStatus.SCHEDULED);
        check("Dolu saat uygun saatlerden çıkar", ctx.schedule.availableSlots(d.getId(), MONDAY, null).size() == 5);
        expect("Hasta başkası adına randevu alamaz", AuthorizationException.class,
                () -> ctx.appointments.book(p2.getId(), d.getId(), MONDAY, LocalTime.of(10, 0)));
        expect("Çalışma saati dışında randevu alınamaz", ValidationException.class,
                () -> ctx.appointments.book(p1.getId(), d.getId(), MONDAY.plusDays(1), LocalTime.of(9, 0)));
        expect("Geçmiş tarihe randevu alınamaz", ValidationException.class,
                () -> ctx.appointments.book(p1.getId(), d.getId(), MONDAY.minusDays(7), LocalTime.of(9, 0)));
        expect("Aynı gün aynı doktordan ikinci randevu alınamaz", ValidationException.class,
                () -> ctx.appointments.book(p1.getId(), d.getId(), MONDAY, LocalTime.of(11, 0)));

        ctx.auth.login("hasta2", "Hasta123");
        expect("Aynı doktor/saatte çakışan randevu oluşturulamaz", ValidationException.class,
                () -> ctx.appointments.book(p2.getId(), d.getId(), MONDAY, LocalTime.of(9, 0)));
        expect("Kısmen çakışan saat de reddedilir", ValidationException.class,
                () -> ctx.appointments.book(p2.getId(), d.getId(), MONDAY, LocalTime.of(9, 15)));
        expect("Hasta başkasının randevusunu göremez", AuthorizationException.class,
                () -> ctx.appointments.getById(a1.getId()));
        Appointment a2 = ctx.appointments.book(p2.getId(), d.getId(), MONDAY, LocalTime.of(9, 30));

        // ---- State: güncelle / iptal ----
        Appointment moved = ctx.appointments.reschedule(a2.getId(), MONDAY, LocalTime.of(11, 0));
        check("Saat güncelleme yeni saati kaydeder", moved.getStartTime().equals(LocalTime.of(11, 0)));
        check("Eski saat yeniden boşa çıkar",
                ctx.schedule.availableSlots(d.getId(), MONDAY, null).stream().anyMatch(s -> s.start().equals(LocalTime.of(9, 30))));
        Appointment cancelled = ctx.appointments.cancel(a2.getId());
        check("İptal sonrası durum İptal", cancelled.getStatus() == AppointmentStatus.CANCELLED);
        check("İptal edilen saat tekrar alınabilir",
                ctx.schedule.availableSlots(d.getId(), MONDAY, null).stream().anyMatch(s -> s.start().equals(LocalTime.of(11, 0))));
        expect("İptal edilmiş randevu tekrar iptal edilemez", IllegalStateTransitionException.class,
                () -> ctx.appointments.cancel(a2.getId()));
        expect("İptal edilmiş randevunun saati güncellenemez", IllegalStateTransitionException.class,
                () -> ctx.appointments.reschedule(a2.getId(), MONDAY, LocalTime.of(10, 0)));

        // ---- State: doktor tarafı ----
        ctx.auth.login("doc", "Doktor123");
        expect("Randevu saatinden 30 dk'dan önce 'Geldi' işaretlenemez", IllegalStateTransitionException.class,
                () -> ctx.appointments.markArrived(a1.getId()));
        expect("Doktor 'Geldi' demeden muayeneyi tamamlayamaz", IllegalStateTransitionException.class,
                () -> ctx.appointments.complete(a1.getId(), "not"));
        expect("Doktor yalnızca kendi randevularını listeler", AuthorizationException.class,
                () -> ctx.appointments.listForDoctor(d.getId() + 999, MONDAY, MONDAY));

        AppContext later = new AppContext(Clock.fixed(ZonedDateTime.of(MONDAY.atTime(9, 5), ZONE).toInstant(), ZONE));
        later.appointments.markArrived(a1.getId());
        Appointment done = later.appointments.complete(a1.getId(), "Kontrol önerildi");
        check("Planlandı → Geldi → Tamamlandı geçişi", done.getStatus() == AppointmentStatus.COMPLETED);
        check("Muayene notu kaydedilir", "Kontrol önerildi".equals(done.getNote()));
        expect("Tamamlanan randevu 'Gelmedi' yapılamaz", IllegalStateTransitionException.class,
                () -> later.appointments.markNoShow(a1.getId()));

        // ---- Observer ----
        check("Observer: hastaya bildirim oluştu", ctx.notificationRepo.countUnread(p1.getId()) > 0);
        check("Observer: audit log yazıldı", !ctx.auditLogRepo.findRecent(50).isEmpty());

        // ---- Çalışma saati değişikliği mevcut randevuları korur ----
        ctx.auth.login("hasta2", "Hasta123");
        Appointment a3 = ctx.appointments.book(p2.getId(), d.getId(), MONDAY.plusDays(7), LocalTime.of(10, 0));
        ctx.auth.login("doc", "Doktor123");
        WorkingHour mon = ctx.schedule.listWorkingHours(d.getId()).get(0);
        expect("Randevuyu dışarıda bırakan çalışma saati silinemez", ValidationException.class,
                () -> ctx.schedule.deleteWorkingHour(mon));
        expect("Doktor başka doktorun çalışma saatini düzenleyemez", AuthorizationException.class,
                () -> ctx.schedule.saveWorkingHour(new WorkingHour(null, p1.getId(), DayOfWeek.FRIDAY, LocalTime.of(9, 0), LocalTime.of(10, 0))));
        expect("Çakışan çalışma aralığı eklenemez", ValidationException.class,
                () -> ctx.schedule.saveWorkingHour(new WorkingHour(null, d.getId(), DayOfWeek.MONDAY, LocalTime.of(11, 0), LocalTime.of(13, 0))));

        // ---- Rol bazlı yetki ----
        expect("Doktor hasta kaydı oluşturamaz", AuthorizationException.class,
                () -> ctx.patients.createByStaff(newPatient("x1", "Xx", "Yy", "05559999999"), "Hasta123"));
        ctx.auth.login("admin", "Admin123");
        expect("Randevusu olan hasta silinemez", ValidationException.class, () -> ctx.patients.delete(p2.getId()));
        expect("Geçersiz e-posta reddedilir", ValidationException.class, () -> {
            Patient bad = newPatient("bad", "Bad", "Mail", "05557777777");
            bad.setEmail("gecersiz");
            ctx.patients.createByStaff(bad, "Hasta123");
        });
        check("Personel tüm randevuları arayabilir",
                ctx.appointments.search(MONDAY, MONDAY.plusDays(7), null, "veli", null).size() == 2);
        check("Türkçe harflerle büyük/küçük harf duyarsız arama (\"YILMAZ\" → Yılmaz)",
                ctx.doctors.search("YILMAZ", null).size() == 1 && ctx.doctors.search("ayşe", null).size() == 1);
        check("Türkçe büyük harf aramada hasta bulunur (\"VELİ\")", ctx.patients.search("VELİ").size() == 1);
        check("Yoğunluk raporu kapasite hesaplar",
                ctx.appointments.workload(MONDAY, MONDAY).get(0).capacity() == 6);
        ctx.settings.update(DurationMode.FIXED, 20, 5);
        check("Strategy: 'Sabit' yöntemde branş süresi yerine varsayılan (20 dk) kullanılır",
                ctx.schedule.slotMinutes(d) == 20);
        ctx.settings.update(DurationMode.BRANCH, 20, 5);
        check("Strategy: 'Branş' yönteminde branş süresi (30 dk) kullanılır", ctx.schedule.slotMinutes(d) == 30);
        ctx.settings.update(DurationMode.DOCTOR, 20, 5);

        // ---- Kalıcılık: bağlantı kapatılıp açıldığında veri durur ----
        DatabaseManager.reset();
        AppContext reopened = new AppContext(CLOCK);
        check("Yeniden açılışta randevular korunur", reopened.appointmentRepo.findById(a3.getId()).isPresent());

        System.out.printf("%n%d test geçti, %d test başarısız.%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static Patient newPatient(String username, String first, String last, String phone) {
        Patient p = (Patient) UserFactory.create(Role.PATIENT, username, first, last, null, phone);
        p.setBirthDate(LocalDate.of(1990, 1, 1));
        return p;
    }

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("  [OK]   " + name);
        } else {
            failed++;
            System.out.println("  [FAIL] " + name);
        }
    }

    private static void expect(String name, Class<? extends Throwable> type, Runnable r) {
        try {
            r.run();
            check(name + " (istisna bekleniyordu)", false);
        } catch (Throwable t) {
            boolean ok = type.isInstance(t);
            if (!ok) {
                System.out.println("         beklenmeyen: " + t);
            }
            check(name, ok);
        }
    }

    @SuppressWarnings("unused")
    private static LocalDateTime at(LocalDate d, int h, int m) {
        return d.atTime(h, m);
    }
}
