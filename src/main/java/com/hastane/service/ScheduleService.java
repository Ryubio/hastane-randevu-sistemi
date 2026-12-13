package com.hastane.service;

import com.hastane.model.Appointment;
import com.hastane.model.Branch;
import com.hastane.model.Doctor;
import com.hastane.model.Role;
import com.hastane.model.TimeSlot;
import com.hastane.model.User;
import com.hastane.model.WorkingHour;
import com.hastane.repository.AppointmentRepository;
import com.hastane.repository.BranchRepository;
import com.hastane.repository.DoctorRepository;
import com.hastane.repository.WorkingHourRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Doktor çalışma saatleri ve uygun randevu saatlerinin hesaplanması. */
public class ScheduleService {

    private final WorkingHourRepository workingHours;
    private final AppointmentRepository appointments;
    private final DoctorRepository doctors;
    private final BranchRepository branches;
    private final SettingsService settings;
    private final Clock clock;
    private final SessionManager session = SessionManager.getInstance();

    public ScheduleService(WorkingHourRepository workingHours, AppointmentRepository appointments,
                           DoctorRepository doctors, BranchRepository branches, SettingsService settings, Clock clock) {
        this.workingHours = workingHours;
        this.appointments = appointments;
        this.doctors = doctors;
        this.branches = branches;
        this.settings = settings;
        this.clock = clock;
    }

    public List<WorkingHour> listWorkingHours(int doctorId) {
        session.requireLoggedIn();
        return workingHours.findByDoctor(doctorId);
    }

    /** Çalışma saatini personel veya doktorun kendisi tanımlayabilir. */
    public WorkingHour saveWorkingHour(WorkingHour w) {
        requireCanManage(w.getDoctorId());
        if (w.getDayOfWeek() == null || w.getStartTime() == null || w.getEndTime() == null) {
            throw new ValidationException("Gün, başlangıç ve bitiş saati seçilmelidir.");
        }
        if (!w.getStartTime().isBefore(w.getEndTime())) {
            throw new ValidationException("Başlangıç saati bitiş saatinden önce olmalıdır.");
        }
        Doctor d = doctor(w.getDoctorId());
        int duration = slotMinutes(d);
        if (w.durationMinutes() < duration) {
            throw new ValidationException("Çalışma aralığı en az bir randevu süresi (" + duration + " dk) uzunluğunda olmalıdır.");
        }
        List<WorkingHour> after = new ArrayList<>();
        for (WorkingHour other : workingHours.findByDoctor(w.getDoctorId())) {
            if (w.getId() != null && w.getId().equals(other.getId())) {
                continue;
            }
            if (other.overlaps(w)) {
                throw new ValidationException("Bu aralık aynı gündeki başka bir çalışma aralığıyla çakışıyor ("
                        + other.getStartTime() + " - " + other.getEndTime() + ").");
            }
            after.add(other);
        }
        after.add(w);
        ensureFutureAppointmentsCovered(w.getDoctorId(), after);
        return workingHours.save(w);
    }

    public void deleteWorkingHour(WorkingHour w) {
        requireCanManage(w.getDoctorId());
        List<WorkingHour> after = workingHours.findByDoctor(w.getDoctorId()).stream()
                .filter(x -> !x.getId().equals(w.getId())).toList();
        ensureFutureAppointmentsCovered(w.getDoctorId(), after);
        workingHours.delete(w.getId());
    }

    /** Değişiklik sonrası ileri tarihli planlı randevular çalışma saatleri dışında kalmamalı. */
    private void ensureFutureAppointmentsCovered(int doctorId, List<WorkingHour> newHours) {
        LocalDateTime now = LocalDateTime.now(clock);
        long outside = appointments.findFutureScheduledByDoctor(doctorId, now.toLocalDate()).stream()
                .filter(a -> a.getStartDateTime().isAfter(now))
                .filter(a -> newHours.stream().noneMatch(h -> h.getDayOfWeek() == a.getDate().getDayOfWeek()
                        && h.covers(a.getStartTime(), a.getEndTime())))
                .count();
        if (outside > 0) {
            throw new ValidationException("Bu değişiklik sonrası " + outside
                    + " planlanmış randevu çalışma saatleri dışında kalıyor. Önce bu randevuları güncelleyiniz veya iptal ediniz.");
        }
    }

    private void requireCanManage(int doctorId) {
        User u = session.requireRole(Role.STAFF, Role.DOCTOR);
        if (u.hasRole(Role.DOCTOR) && u.getId() != doctorId) {
            throw new AuthorizationException("Yalnızca kendi çalışma saatlerinizi düzenleyebilirsiniz.");
        }
    }

    /** Seçili Strategy'ye göre doktorun randevu süresi. */
    public int slotMinutes(Doctor d) {
        Branch b = branches.findById(d.getBranchId()).orElse(null);
        return settings.currentStrategy().durationMinutes(d, b);
    }

    public boolean isWithinWorkingHours(int doctorId, LocalDate date, LocalTime start, LocalTime end) {
        return workingHours.findByDoctorAndDay(doctorId, date.getDayOfWeek()).stream()
                .anyMatch(h -> h.covers(start, end));
    }

    /**
     * Seçilen doktorun seçilen tarihteki boş saatleri: çalışma saatleri randevu süresine bölünür,
     * dolu (iptal edilmemiş) randevularla çakışanlar ve geçmiş saatler çıkarılır.
     *
     * @param excludeAppointmentId saat güncellemede randevunun kendi saati boş sayılsın diye
     */
    public List<TimeSlot> availableSlots(int doctorId, LocalDate date, Integer excludeAppointmentId) {
        session.requireLoggedIn();
        LocalDateTime now = LocalDateTime.now(clock);
        Doctor d = doctor(doctorId);
        if (!d.isActive() || date == null || date.isBefore(now.toLocalDate())) {
            return List.of();
        }
        int duration = slotMinutes(d);
        List<Appointment> busy = appointments.findActiveByDoctorAndDate(doctorId, date).stream()
                .filter(a -> excludeAppointmentId == null || !excludeAppointmentId.equals(a.getId()))
                .toList();
        List<TimeSlot> result = new ArrayList<>();
        for (WorkingHour h : workingHours.findByDoctorAndDay(doctorId, date.getDayOfWeek())) {
            LocalTime t = h.getStartTime();
            while (!t.plusMinutes(duration).isAfter(h.getEndTime()) && t.plusMinutes(duration).isAfter(t)) {
                TimeSlot slot = new TimeSlot(t, t.plusMinutes(duration));
                boolean past = !LocalDateTime.of(date, t).isAfter(now);
                boolean taken = busy.stream().anyMatch(a -> slot.overlaps(a.getStartTime(), a.getEndTime()));
                if (!past && !taken) {
                    result.add(slot);
                }
                t = t.plusMinutes(duration);
            }
        }
        return result;
    }

    /** Verilen tarih aralığında doktorun teorik randevu kapasitesi. */
    public int capacity(Doctor d, LocalDate from, LocalDate to) {
        int duration = slotMinutes(d);
        List<WorkingHour> hours = workingHours.findByDoctor(d.getId());
        int total = 0;
        for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
            for (WorkingHour h : hours) {
                if (h.getDayOfWeek() == day.getDayOfWeek()) {
                    total += (int) (h.durationMinutes() / duration);
                }
            }
        }
        return total;
    }

    public double weeklyHours(int doctorId) {
        return workingHours.findByDoctor(doctorId).stream().mapToLong(WorkingHour::durationMinutes).sum() / 60.0;
    }

    private Doctor doctor(int id) {
        return doctors.findById(id).orElseThrow(() -> new ValidationException("Doktor bulunamadı."));
    }
}
