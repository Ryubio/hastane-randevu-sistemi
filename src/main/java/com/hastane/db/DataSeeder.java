package com.hastane.db;

import com.hastane.AppContext;
import com.hastane.factory.UserFactory;
import com.hastane.model.Appointment;
import com.hastane.model.AppointmentStatus;
import com.hastane.model.Branch;
import com.hastane.model.Doctor;
import com.hastane.model.Patient;
import com.hastane.model.Polyclinic;
import com.hastane.model.Role;
import com.hastane.model.Staff;
import com.hastane.model.WorkingHour;
import com.hastane.service.PasswordHasher;
import com.hastane.service.SettingsService;
import com.hastane.strategy.DurationMode;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Veritabanı boşsa örnek veri yükler (ilk çalıştırma). Uygulama kapatılıp açıldığında
 * veriler korunur; seed yalnızca hiç kullanıcı yokken çalışır.
 */
public final class DataSeeder {

    private DataSeeder() {
    }

    public static void seedIfEmpty(AppContext ctx) {
        if (ctx.userRepo.countByRole(Role.STAFF) > 0) {
            return;
        }
        DatabaseManager.getInstance().inTransaction(() -> seed(ctx));
    }

    private static void seed(AppContext ctx) {
        ctx.settingsRepo.put(SettingsService.KEY_DURATION_MODE, DurationMode.DOCTOR.name());
        ctx.settingsRepo.put(SettingsService.KEY_DEFAULT_MINUTES, "20");
        ctx.settingsRepo.put(SettingsService.KEY_MAX_ACTIVE_PER_PATIENT, "5");

        Branch kardiyoloji = ctx.branchRepo.save(new Branch(null, "Kardiyoloji", 20));
        Branch dahiliye = ctx.branchRepo.save(new Branch(null, "Dahiliye", 15));
        Branch goz = ctx.branchRepo.save(new Branch(null, "Göz Hastalıkları", 15));
        Branch ortopedi = ctx.branchRepo.save(new Branch(null, "Ortopedi", 20));
        Branch kbb = ctx.branchRepo.save(new Branch(null, "Kulak Burun Boğaz", null));
        Branch pediatri = ctx.branchRepo.save(new Branch(null, "Çocuk Sağlığı", 15));

        Polyclinic kp1 = poly(ctx, "Kardiyoloji Polikliniği 1", kardiyoloji, "A Blok Kat 2");
        Polyclinic dp1 = poly(ctx, "Dahiliye Polikliniği 1", dahiliye, "A Blok Kat 1");
        Polyclinic dp2 = poly(ctx, "Dahiliye Polikliniği 2", dahiliye, "A Blok Kat 1");
        Polyclinic gp1 = poly(ctx, "Göz Polikliniği", goz, "B Blok Kat 1");
        Polyclinic op1 = poly(ctx, "Ortopedi Polikliniği", ortopedi, "B Blok Kat 2");
        Polyclinic kbp = poly(ctx, "KBB Polikliniği", kbb, "B Blok Kat 3");
        Polyclinic pp1 = poly(ctx, "Çocuk Polikliniği", pediatri, "C Blok Zemin");

        Staff staff = (Staff) UserFactory.create(Role.STAFF, "personel", "Elif", "Kaya", "personel@hastane.local", "05320000001");
        staff.setDepartment("Hasta Kabul");
        staff.setPasswordHash(PasswordHasher.hash("Personel123"));
        ctx.staffRepo.save(staff);

        Doctor d1 = doctor(ctx, "dr.ayse", "Ayşe", "Yılmaz", "Prof. Dr.", kardiyoloji, kp1, null);
        Doctor d2 = doctor(ctx, "dr.mehmet", "Mehmet", "Demir", "Uzm. Dr.", dahiliye, dp1, null);
        Doctor d3 = doctor(ctx, "dr.zeynep", "Zeynep", "Çelik", "Uzm. Dr.", dahiliye, dp2, 30);
        Doctor d4 = doctor(ctx, "dr.can", "Can", "Arslan", "Op. Dr.", goz, gp1, null);
        Doctor d5 = doctor(ctx, "dr.selin", "Selin", "Şahin", "Doç. Dr.", ortopedi, op1, null);
        Doctor d6 = doctor(ctx, "dr.burak", "Burak", "Öztürk", "Uzm. Dr.", kbb, kbp, null);
        Doctor d7 = doctor(ctx, "dr.deniz", "Deniz", "Aydın", "Uzm. Dr.", pediatri, pp1, null);

        for (Doctor d : List.of(d1, d2, d3, d4, d5, d6, d7)) {
            for (DayOfWeek day : List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                    DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)) {
                if (d == d5 && day == DayOfWeek.WEDNESDAY) {
                    continue; // ortopedi doktoru çarşamba ameliyatta
                }
                ctx.workingHourRepo.save(new WorkingHour(null, d.getId(), day, LocalTime.of(9, 0), LocalTime.of(12, 0)));
                ctx.workingHourRepo.save(new WorkingHour(null, d.getId(), day, LocalTime.of(13, 0), LocalTime.of(17, 0)));
            }
        }
        ctx.workingHourRepo.save(new WorkingHour(null, d2.getId(), DayOfWeek.SATURDAY, LocalTime.of(9, 0), LocalTime.of(13, 0)));

        Patient p1 = patient(ctx, "hasta", "Ahmet", "Koç", "P100001", "ahmet.koc@ornek.com", "05551112233", LocalDate.of(1990, 5, 14), "Erkek");
        Patient p2 = patient(ctx, "fatma.yildiz", "Fatma", "Yıldız", "P100002", "fatma@ornek.com", "05552223344", LocalDate.of(1985, 11, 2), "Kadın");
        Patient p3 = patient(ctx, "ali.kurt", "Ali", "Kurt", "P100003", null, "05553334455", LocalDate.of(2001, 1, 20), "Erkek");
        Patient p4 = patient(ctx, "merve.tas", "Merve", "Taş", "P100004", "merve@ornek.com", "05554445566", LocalDate.of(1995, 7, 9), "Kadın");

        LocalDate today = LocalDate.now();
        LocalDate lastWeek = previousWeekday(today.minusDays(7));
        LocalDate twoWeeksAgo = previousWeekday(today.minusDays(14));
        LocalDate next = nextWeekday(today.plusDays(1));
        LocalDate next2 = nextWeekday(next.plusDays(1));
        LocalDate ortopediDay = next2.getDayOfWeek() == DayOfWeek.WEDNESDAY ? nextWeekday(next2.plusDays(1)) : next2;

        List<Appointment> list = new ArrayList<>();
        list.add(appt(p1, d1, twoWeeksAgo, "09:00", 20, AppointmentStatus.COMPLETED, "Tansiyon takibi önerildi. EKG normal."));
        list.add(appt(p1, d2, lastWeek, "10:00", 15, AppointmentStatus.NO_SHOW, null));
        list.add(appt(p1, d1, next, "10:00", 20, AppointmentStatus.SCHEDULED, null));
        list.add(appt(p1, d4, next2, "14:00", 15, AppointmentStatus.SCHEDULED, null));
        list.add(appt(p2, d1, next, "09:00", 20, AppointmentStatus.SCHEDULED, null));
        list.add(appt(p2, d3, lastWeek, "13:00", 30, AppointmentStatus.COMPLETED, "Kan tahlili istendi."));
        list.add(appt(p3, d1, next, "11:00", 20, AppointmentStatus.CANCELLED, null));
        list.add(appt(p3, d5, ortopediDay, "09:20", 20, AppointmentStatus.SCHEDULED, null));
        list.add(appt(p4, d2, next, "15:00", 15, AppointmentStatus.SCHEDULED, null));
        list.add(appt(p4, d7, twoWeeksAgo, "16:00", 15, AppointmentStatus.COMPLETED, null));
        list.forEach(ctx.appointmentRepo::save);
    }

    private static Polyclinic poly(AppContext ctx, String name, Branch b, String location) {
        Polyclinic p = new Polyclinic();
        p.setName(name);
        p.setBranchId(b.getId());
        p.setLocation(location);
        return ctx.polyclinicRepo.save(p);
    }

    private static Doctor doctor(AppContext ctx, String username, String first, String last, String title,
                                 Branch b, Polyclinic p, Integer slot) {
        Doctor d = (Doctor) UserFactory.create(Role.DOCTOR, username, first, last, username + "@hastane.local",
                "0532" + String.format("%07d", Math.abs(username.hashCode()) % 10_000_000));
        d.setTitle(title);
        d.setBranchId(b.getId());
        d.setPolyclinicId(p.getId());
        d.setSlotMinutes(slot);
        d.setPasswordHash(PasswordHasher.hash("Doktor123"));
        return ctx.doctorRepo.save(d);
    }

    private static Patient patient(AppContext ctx, String username, String first, String last, String no,
                                   String email, String phone, LocalDate birth, String gender) {
        Patient p = (Patient) UserFactory.create(Role.PATIENT, username, first, last, email, phone);
        p.setPatientNo(no);
        p.setBirthDate(birth);
        p.setGender(gender);
        p.setAddress("Kırklareli");
        p.setPasswordHash(PasswordHasher.hash("Hasta123"));
        return ctx.patientRepo.save(p);
    }

    private static Appointment appt(Patient p, Doctor d, LocalDate date, String start, int minutes,
                                    AppointmentStatus status, String note) {
        Appointment a = new Appointment();
        a.setPatientId(p.getId());
        a.setDoctorId(d.getId());
        a.setDate(date);
        a.setStartTime(LocalTime.parse(start));
        a.setEndTime(LocalTime.parse(start).plusMinutes(minutes));
        a.setStatus(status);
        a.setNote(note);
        return a;
    }

    private static LocalDate nextWeekday(LocalDate d) {
        while (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) {
            d = d.plusDays(1);
        }
        return d;
    }

    private static LocalDate previousWeekday(LocalDate d) {
        while (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) {
            d = d.minusDays(1);
        }
        return d;
    }
}
