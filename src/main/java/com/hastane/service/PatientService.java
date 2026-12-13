package com.hastane.service;

import com.hastane.model.Patient;
import com.hastane.model.Role;
import com.hastane.model.User;
import com.hastane.repository.AppointmentRepository;
import com.hastane.repository.PatientRepository;
import com.hastane.repository.UserRepository;

import java.time.LocalDate;
import java.util.List;

public class PatientService {

    private final PatientRepository patients;
    private final UserRepository users;
    private final AppointmentRepository appointments;
    private final SessionManager session = SessionManager.getInstance();

    public PatientService(PatientRepository patients, UserRepository users, AppointmentRepository appointments) {
        this.patients = patients;
        this.users = users;
        this.appointments = appointments;
    }

    /** Giriş ekranındaki "Kayıt Ol" ile hastanın kendi kaydını oluşturması (oturum gerekmez). */
    public Patient register(Patient p, String password, String confirm) {
        if (!password.equals(confirm)) {
            throw new ValidationException("Şifre ile tekrarı eşleşmiyor.");
        }
        return create(p, password);
    }

    /** Personelin yeni hasta kaydı oluşturması. */
    public Patient createByStaff(Patient p, String password) {
        session.requireRole(Role.STAFF);
        return create(p, password);
    }

    private Patient create(Patient p, String password) {
        p.setId(null);
        Validator.password(password);
        validate(p);
        if (p.getPatientNo() == null || p.getPatientNo().isBlank()) {
            p.setPatientNo(patients.nextPatientNo());
        }
        p.setPasswordHash(PasswordHasher.hash(password));
        p.setActive(true);
        return patients.save(p);
    }

    /** Personelin hasta kaydını güncellemesi (tüm alanlar). */
    public Patient update(Patient p) {
        session.requireRole(Role.STAFF);
        validate(p);
        return patients.save(p);
    }

    /** Hastanın kendi profilinde yalnızca iletişim bilgilerini güncellemesi. */
    public Patient updateOwnProfile(String email, String phone, String address) {
        User u = session.requireRole(Role.PATIENT);
        Patient p = patients.findById(u.getId()).orElseThrow();
        p.setEmail(email);
        p.setPhone(phone);
        p.setAddress(address == null ? null : address.trim());
        validate(p);
        patients.save(p);
        u.setEmail(p.getEmail());
        u.setPhone(p.getPhone());
        if (u instanceof Patient sp) {
            sp.setAddress(p.getAddress());
        }
        return p;
    }

    public void delete(int patientId) {
        session.requireRole(Role.STAFF);
        if (appointments.countByPatient(patientId) > 0) {
            throw new ValidationException("Randevu geçmişi olan hasta silinemez. Bunun yerine kaydı pasif yapabilirsiniz.");
        }
        patients.delete(patientId);
    }

    public void setActive(int patientId, boolean active) {
        session.requireRole(Role.STAFF);
        Patient p = patients.findById(patientId).orElseThrow(() -> new ValidationException("Hasta bulunamadı."));
        p.setActive(active);
        patients.save(p);
    }

    public List<Patient> search(String text) {
        session.requireRole(Role.STAFF);
        return patients.search(text);
    }

    /** Hasta kendini, personel herkesi, doktor yalnızca kendisinden randevusu olan hastayı görebilir. */
    public Patient getById(int patientId) {
        User u = session.requireLoggedIn();
        boolean allowed = switch (u.getRole()) {
            case STAFF -> true;
            case PATIENT -> u.getId() == patientId;
            case DOCTOR -> appointments.existsForDoctorAndPatient(u.getId(), patientId);
        };
        if (!allowed) {
            throw new AuthorizationException("Bu hastanın bilgilerini görüntüleme yetkiniz yok.");
        }
        return patients.findById(patientId).orElseThrow(() -> new ValidationException("Hasta bulunamadı."));
    }

    private void validate(Patient p) {
        UserValidation.validateCommon(p, users, false);
        if (p.getBirthDate() != null && p.getBirthDate().isAfter(LocalDate.now())) {
            throw new ValidationException("Doğum tarihi bugünden sonra olamaz.");
        }
        if (p.getPatientNo() != null && !p.getPatientNo().isBlank()
                && patients.patientNoExists(p.getPatientNo(), p.getId())) {
            throw new ValidationException("Bu hasta numarası zaten kayıtlı.");
        }
    }
}
