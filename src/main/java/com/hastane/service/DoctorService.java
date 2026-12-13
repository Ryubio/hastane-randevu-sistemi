package com.hastane.service;

import com.hastane.model.Doctor;
import com.hastane.model.Polyclinic;
import com.hastane.model.Role;
import com.hastane.model.User;
import com.hastane.repository.AppointmentRepository;
import com.hastane.repository.DoctorRepository;
import com.hastane.repository.PolyclinicRepository;
import com.hastane.repository.UserRepository;

import java.util.List;

public class DoctorService {

    private final DoctorRepository doctors;
    private final UserRepository users;
    private final PolyclinicRepository polyclinics;
    private final AppointmentRepository appointments;
    private final SessionManager session = SessionManager.getInstance();

    public DoctorService(DoctorRepository doctors, UserRepository users, PolyclinicRepository polyclinics,
                         AppointmentRepository appointments) {
        this.doctors = doctors;
        this.users = users;
        this.polyclinics = polyclinics;
        this.appointments = appointments;
    }

    public Doctor create(Doctor d, String password) {
        session.requireRole(Role.STAFF);
        d.setId(null);
        Validator.password(password);
        validate(d);
        d.setPasswordHash(PasswordHasher.hash(password));
        d.setActive(true);
        return doctors.save(d);
    }

    public Doctor update(Doctor d) {
        session.requireRole(Role.STAFF);
        validate(d);
        if (!d.isActive() && !appointments.findFutureScheduledByDoctor(d.getId(), java.time.LocalDate.now()).isEmpty()) {
            throw new ValidationException("Doktorun ileri tarihli planlanmış randevuları var. Önce bu randevuları iptal ediniz.");
        }
        return doctors.save(d);
    }

    public void delete(int doctorId) {
        session.requireRole(Role.STAFF);
        if (appointments.countByDoctor(doctorId) > 0) {
            throw new ValidationException("Randevu kaydı olan doktor silinemez. Bunun yerine kaydı pasif yapabilirsiniz.");
        }
        doctors.delete(doctorId);
    }

    public void setActive(int doctorId, boolean active) {
        session.requireRole(Role.STAFF);
        Doctor d = getById(doctorId);
        if (!active && !appointments.findFutureScheduledByDoctor(doctorId, java.time.LocalDate.now()).isEmpty()) {
            throw new ValidationException("Doktorun ileri tarihli planlanmış randevuları var. Önce bu randevuları iptal ediniz.");
        }
        d.setActive(active);
        doctors.save(d);
    }

    /** Hastalar ve personel doktorları ad, soyad veya branşa göre arayabilir. */
    public List<Doctor> search(String text, Integer branchId) {
        User u = session.requireLoggedIn();
        return doctors.search(text, branchId, !u.hasRole(Role.STAFF));
    }

    public List<Doctor> listActiveByBranch(Integer branchId) {
        session.requireLoggedIn();
        return doctors.search("", branchId, true);
    }

    public Doctor getById(int id) {
        session.requireLoggedIn();
        return doctors.findById(id).orElseThrow(() -> new ValidationException("Doktor bulunamadı."));
    }

    private void validate(Doctor d) {
        UserValidation.validateCommon(d, users, true);
        if (d.getBranchId() == null) {
            throw new ValidationException("Doktor için branş seçmelisiniz.");
        }
        if (d.getPolyclinicId() != null) {
            Polyclinic p = polyclinics.findById(d.getPolyclinicId())
                    .orElseThrow(() -> new ValidationException("Poliklinik bulunamadı."));
            if (!p.getBranchId().equals(d.getBranchId())) {
                throw new ValidationException("Seçilen poliklinik doktorun branşına ait değil.");
            }
        }
        if (d.getSlotMinutes() != null) {
            Validator.minutes(d.getSlotMinutes(), "Doktor randevu süresi");
        }
    }
}
