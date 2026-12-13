package com.hastane.service;

import com.hastane.db.DatabaseManager;
import com.hastane.model.Appointment;
import com.hastane.model.AppointmentAction;
import com.hastane.model.AppointmentStatus;
import com.hastane.model.AuditEntry;
import com.hastane.model.Doctor;
import com.hastane.model.Patient;
import com.hastane.model.Role;
import com.hastane.model.User;
import com.hastane.observer.AppointmentEvent;
import com.hastane.observer.AppointmentEventPublisher;
import com.hastane.observer.AppointmentEventType;
import com.hastane.repository.AppointmentRepository;
import com.hastane.repository.AuditLogRepository;
import com.hastane.repository.DoctorRepository;
import com.hastane.repository.PatientRepository;
import com.hastane.state.IllegalStateTransitionException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Randevu iş kuralları. Durum geçişleri State nesnelerine, süre hesabı Strategy'ye,
 * yan etkiler (bildirim, kayıt, ekran yenileme) Observer'lara devredilir.
 */
public class AppointmentService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final AppointmentRepository appointments;
    private final PatientRepository patients;
    private final DoctorRepository doctors;
    private final AuditLogRepository auditLog;
    private final ScheduleService schedule;
    private final SettingsService settings;
    private final AppointmentEventPublisher publisher;
    private final Clock clock;
    private final SessionManager session = SessionManager.getInstance();

    public AppointmentService(AppointmentRepository appointments, PatientRepository patients, DoctorRepository doctors,
                              AuditLogRepository auditLog, ScheduleService schedule, SettingsService settings,
                              AppointmentEventPublisher publisher, Clock clock) {
        this.appointments = appointments;
        this.patients = patients;
        this.doctors = doctors;
        this.auditLog = auditLog;
        this.schedule = schedule;
        this.settings = settings;
        this.publisher = publisher;
        this.clock = clock;
    }

    public LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    // ------------------------------------------------------------------ oluşturma

    /** Hasta kendisi için, personel herhangi bir hasta için randevu oluşturabilir. */
    public Appointment book(int patientId, int doctorId, LocalDate date, LocalTime start) {
        User actor = session.requireRole(Role.PATIENT, Role.STAFF);
        if (actor.hasRole(Role.PATIENT) && actor.getId() != patientId) {
            throw new AuthorizationException("Yalnızca kendiniz için randevu oluşturabilirsiniz.");
        }
        if (date == null || start == null) {
            throw new ValidationException("Tarih ve saat seçmelisiniz.");
        }
        Patient patient = patients.findById(patientId).orElseThrow(() -> new ValidationException("Hasta bulunamadı."));
        Doctor doctor = doctors.findById(doctorId).orElseThrow(() -> new ValidationException("Doktor bulunamadı."));
        if (!patient.isActive()) {
            throw new ValidationException("Pasif durumdaki hasta için randevu oluşturulamaz.");
        }
        if (!doctor.isActive()) {
            throw new ValidationException("Seçilen doktor şu anda randevu kabul etmiyor.");
        }
        LocalTime end = start.plusMinutes(schedule.slotMinutes(doctor));
        long active = appointments.findByPatient(patientId).stream()
                .filter(a -> a.getStatus() == AppointmentStatus.SCHEDULED && a.getStartDateTime().isAfter(now())).count();
        if (active >= settings.getMaxActivePerPatient()) {
            throw new ValidationException("Aynı anda en fazla " + settings.getMaxActivePerPatient()
                    + " aktif randevunuz olabilir.");
        }
        Appointment a = new Appointment();
        a.setPatientId(patientId);
        a.setDoctorId(doctorId);
        a.setDate(date);
        a.setStartTime(start);
        a.setEndTime(end);
        a.setStatus(AppointmentStatus.SCHEDULED);
        DatabaseManager.getInstance().inTransaction(() -> {
            validateSlot(a.getPatientId(), doctorId, date, start, end, null);
            appointments.save(a);
        });
        Appointment saved = reload(a.getId());
        publisher.publish(new AppointmentEvent(AppointmentEventType.CREATED, saved, actor, null));
        return saved;
    }

    /** Randevu kurallarının tamamı: geçmiş, çalışma saati, doktor çakışması, hasta çakışması. */
    private void validateSlot(int patientId, int doctorId, LocalDate date, LocalTime start, LocalTime end, Integer excludeId) {
        if (!LocalDateTime.of(date, start).isAfter(now())) {
            throw new ValidationException("Geçmiş bir tarih veya saat için randevu oluşturulamaz.");
        }
        if (!end.isAfter(start)) {
            throw new ValidationException("Randevu gün sonunu aşamaz.");
        }
        if (!schedule.isWithinWorkingHours(doctorId, date, start, end)) {
            throw new ValidationException("Seçilen saat doktorun çalışma saatleri dışında.");
        }
        if (appointments.doctorHasConflict(doctorId, date, start, end, excludeId)) {
            throw new ValidationException("Bu saatte doktorun başka bir randevusu var. Lütfen başka bir saat seçiniz.");
        }
        if (appointments.patientHasConflict(patientId, date, start, end, excludeId)) {
            throw new ValidationException("Hastanın aynı saatte başka bir randevusu var.");
        }
        if (appointments.patientHasScheduledWithDoctorOn(patientId, doctorId, date, excludeId)) {
            throw new ValidationException("Aynı gün aynı doktordan yalnızca bir randevu alınabilir.");
        }
    }

    // ------------------------------------------------------------------ güncelleme

    public Appointment reschedule(int appointmentId, LocalDate newDate, LocalTime newStart) {
        User actor = session.requireRole(Role.PATIENT, Role.STAFF);
        Appointment a = loadWithAccess(appointmentId);
        ensureAllowed(a, AppointmentAction.RESCHEDULE);
        if (newDate == null || newStart == null) {
            throw new ValidationException("Yeni tarih ve saat seçmelisiniz.");
        }
        Doctor doctor = doctors.findById(a.getDoctorId()).orElseThrow();
        LocalTime newEnd = newStart.plusMinutes(schedule.slotMinutes(doctor));
        String old = a.getDate().format(DATE) + " " + a.getStartTime();
        DatabaseManager.getInstance().inTransaction(() -> {
            validateSlot(a.getPatientId(), a.getDoctorId(), newDate, newStart, newEnd, a.getId());
            a.reschedule(newDate, newStart, newEnd, now());
            appointments.save(a);
        });
        publisher.publish(new AppointmentEvent(AppointmentEventType.RESCHEDULED, a, actor, "Önceki saat: " + old));
        return a;
    }

    public Appointment cancel(int appointmentId) {
        User actor = session.requireLoggedIn();
        Appointment a = loadWithAccess(appointmentId);
        a.cancel(now());
        appointments.save(a);
        publisher.publish(new AppointmentEvent(AppointmentEventType.CANCELLED, a, actor, null));
        return a;
    }

    /** Hasta geldi - doktor veya personel (hasta kabul) işaretleyebilir. */
    public Appointment markArrived(int appointmentId) {
        return changeStatus(appointmentId, a -> a.markArrived(now()), Role.DOCTOR, Role.STAFF);
    }

    public Appointment markNoShow(int appointmentId) {
        return changeStatus(appointmentId, a -> a.markNoShow(now()), Role.DOCTOR, Role.STAFF);
    }

    /** Muayeneyi yalnızca randevunun doktoru tamamlayabilir. */
    public Appointment complete(int appointmentId, String note) {
        return changeStatus(appointmentId, a -> {
            a.complete(now());
            if (note != null && !note.isBlank()) {
                a.setNote(note.trim());
            }
        }, Role.DOCTOR);
    }

    public Appointment updateNote(int appointmentId, String note) {
        User actor = session.requireRole(Role.DOCTOR);
        Appointment a = loadWithAccess(appointmentId);
        if (a.getStatus() == AppointmentStatus.CANCELLED) {
            throw new ValidationException("İptal edilmiş randevuya not eklenemez.");
        }
        if (note != null && note.length() > 1000) {
            throw new ValidationException("Not en fazla 1000 karakter olabilir.");
        }
        a.setNote(note == null || note.isBlank() ? null : note.trim());
        appointments.save(a);
        publisher.publish(new AppointmentEvent(AppointmentEventType.NOTE_UPDATED, a, actor, null));
        return a;
    }

    private Appointment changeStatus(int appointmentId, Consumer<Appointment> transition, Role... roles) {
        User actor = session.requireRole(roles);
        Appointment a = loadWithAccess(appointmentId);
        AppointmentStatus before = a.getStatus();
        transition.accept(a);
        appointments.save(a);
        publisher.publish(new AppointmentEvent(AppointmentEventType.STATUS_CHANGED, a, actor,
                before.getLabel() + " → " + a.getStatus().getLabel()));
        return a;
    }

    private void ensureAllowed(Appointment a, AppointmentAction action) {
        if (!a.allowedActions(now()).contains(action)) {
            throw new IllegalStateTransitionException(String.format(
                    "'%s' durumundaki veya saati geçmiş randevu için '%s' işlemi yapılamaz.",
                    a.getStatus().getLabel(), action.getLabel()));
        }
    }

    // ------------------------------------------------------------------ sorgular

    public Set<AppointmentAction> allowedActions(Appointment a) {
        return a.allowedActions(now());
    }

    public Appointment getById(int id) {
        return loadWithAccess(id);
    }

    public List<Appointment> listForPatient(int patientId) {
        User u = session.requireRole(Role.PATIENT, Role.STAFF);
        if (u.hasRole(Role.PATIENT) && u.getId() != patientId) {
            throw new AuthorizationException("Yalnızca kendi randevularınızı görüntüleyebilirsiniz.");
        }
        return appointments.findByPatient(patientId);
    }

    /** Aktif (planlanmış/gelmiş ve saati geçmemiş) randevular. */
    public List<Appointment> upcomingForPatient(int patientId) {
        LocalDateTime n = now();
        return listForPatient(patientId).stream()
                .filter(a -> (a.getStatus() == AppointmentStatus.SCHEDULED && a.getStartDateTime().isAfter(n))
                        || a.getStatus() == AppointmentStatus.ARRIVED)
                .sorted((x, y) -> x.getStartDateTime().compareTo(y.getStartDateTime()))
                .toList();
    }

    /** Geçmiş randevular ve sonuçlanmış durumlar. */
    public List<Appointment> historyForPatient(int patientId) {
        List<Appointment> upcoming = upcomingForPatient(patientId);
        return listForPatient(patientId).stream()
                .filter(a -> upcoming.stream().noneMatch(u -> u.getId().equals(a.getId())))
                .toList();
    }

    public List<Appointment> listForDoctor(int doctorId, LocalDate from, LocalDate to) {
        User u = session.requireRole(Role.DOCTOR, Role.STAFF);
        if (u.hasRole(Role.DOCTOR) && u.getId() != doctorId) {
            throw new AuthorizationException("Yalnızca kendi randevularınızı görüntüleyebilirsiniz.");
        }
        return appointments.findByDoctorBetween(doctorId, from, to);
    }

    public List<Appointment> search(LocalDate from, LocalDate to, Integer doctorId, String patientText,
                                    AppointmentStatus status) {
        session.requireRole(Role.STAFF);
        if (from == null || to == null || from.isAfter(to)) {
            throw new ValidationException("Başlangıç tarihi bitiş tarihinden sonra olamaz.");
        }
        return appointments.search(from, to, doctorId, patientText, status);
    }

    public List<DoctorWorkload> workload(LocalDate from, LocalDate to) {
        session.requireRole(Role.STAFF);
        if (from.isAfter(to)) {
            throw new ValidationException("Başlangıç tarihi bitiş tarihinden sonra olamaz.");
        }
        Map<Integer, AppointmentRepository.DoctorLoad> loads = appointments.loadByDoctor(from, to).stream()
                .collect(Collectors.toMap(AppointmentRepository.DoctorLoad::doctorId, l -> l));
        List<DoctorWorkload> rows = new ArrayList<>();
        for (Doctor d : doctors.findAll()) {
            var l = loads.getOrDefault(d.getId(), new AppointmentRepository.DoctorLoad(d.getId(), 0, 0, 0, 0));
            rows.add(new DoctorWorkload(d, schedule.weeklyHours(d.getId()), schedule.capacity(d, from, to),
                    l.total(), l.completed(), l.noShow(), l.cancelled()));
        }
        return rows;
    }

    public List<AuditEntry> recentAudit(int limit) {
        session.requireRole(Role.STAFF);
        return auditLog.findRecent(limit);
    }

    // ------------------------------------------------------------------ yetki

    /**
     * Randevuya erişim kuralı: hasta yalnızca kendi randevusunu, doktor yalnızca kendisine ait
     * randevuyu görebilir; personel tüm randevulara erişebilir.
     */
    private Appointment loadWithAccess(int id) {
        User u = session.requireLoggedIn();
        Appointment a = reload(id);
        boolean allowed = switch (u.getRole()) {
            case STAFF -> true;
            case PATIENT -> a.getPatientId() == u.getId();
            case DOCTOR -> a.getDoctorId() == u.getId();
        };
        if (!allowed) {
            throw new AuthorizationException("Bu randevuya erişim yetkiniz yok.");
        }
        return a;
    }

    private Appointment reload(int id) {
        return appointments.findById(id).orElseThrow(() -> new ValidationException("Randevu bulunamadı."));
    }
}
