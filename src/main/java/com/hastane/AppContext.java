package com.hastane;

import com.hastane.observer.AppointmentEventPublisher;
import com.hastane.observer.AuditLogObserver;
import com.hastane.observer.NotificationObserver;
import com.hastane.repository.AppointmentRepository;
import com.hastane.repository.AuditLogRepository;
import com.hastane.repository.BranchRepository;
import com.hastane.repository.DoctorRepository;
import com.hastane.repository.NotificationRepository;
import com.hastane.repository.PatientRepository;
import com.hastane.repository.PolyclinicRepository;
import com.hastane.repository.SettingsRepository;
import com.hastane.repository.StaffRepository;
import com.hastane.repository.UserRepository;
import com.hastane.repository.WorkingHourRepository;
import com.hastane.service.AppointmentService;
import com.hastane.service.AuthService;
import com.hastane.service.BranchService;
import com.hastane.service.DoctorService;
import com.hastane.service.NotificationService;
import com.hastane.service.PatientService;
import com.hastane.service.ScheduleService;
import com.hastane.service.SettingsService;

import java.time.Clock;

/**
 * Composition root: repository, servis ve gözlemci nesnelerini bir kez oluşturup birbirine bağlar.
 * Arayüz katmanı servislere yalnızca bu nesne üzerinden ulaşır.
 */
public class AppContext {

    public final UserRepository userRepo = new UserRepository();
    public final PatientRepository patientRepo = new PatientRepository();
    public final DoctorRepository doctorRepo = new DoctorRepository();
    public final StaffRepository staffRepo = new StaffRepository();
    public final BranchRepository branchRepo = new BranchRepository();
    public final PolyclinicRepository polyclinicRepo = new PolyclinicRepository();
    public final WorkingHourRepository workingHourRepo = new WorkingHourRepository();
    public final AppointmentRepository appointmentRepo = new AppointmentRepository();
    public final NotificationRepository notificationRepo = new NotificationRepository();
    public final AuditLogRepository auditLogRepo = new AuditLogRepository();
    public final SettingsRepository settingsRepo = new SettingsRepository();

    public final AppointmentEventPublisher events = new AppointmentEventPublisher();

    public final AuthService auth;
    public final PatientService patients;
    public final DoctorService doctors;
    public final BranchService branches;
    public final SettingsService settings;
    public final ScheduleService schedule;
    public final AppointmentService appointments;
    public final NotificationService notifications;

    public AppContext() {
        this(Clock.systemDefaultZone());
    }

    public AppContext(Clock clock) {
        auth = new AuthService(userRepo, patientRepo, doctorRepo, staffRepo);
        patients = new PatientService(patientRepo, userRepo, appointmentRepo);
        doctors = new DoctorService(doctorRepo, userRepo, polyclinicRepo, appointmentRepo);
        branches = new BranchService(branchRepo, polyclinicRepo, doctorRepo);
        settings = new SettingsService(settingsRepo);
        schedule = new ScheduleService(workingHourRepo, appointmentRepo, doctorRepo, branchRepo, settings, clock);
        appointments = new AppointmentService(appointmentRepo, patientRepo, doctorRepo, auditLogRepo, schedule,
                settings, events, clock);
        notifications = new NotificationService(notificationRepo);

        // Kalıcı gözlemciler: her randevu olayında bildirim ve sistem kaydı oluşturulur.
        events.subscribe(new NotificationObserver(notificationRepo));
        events.subscribe(new AuditLogObserver(auditLogRepo));
    }
}
