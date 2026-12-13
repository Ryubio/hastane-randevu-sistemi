package com.hastane.service;

import com.hastane.model.Role;
import com.hastane.model.User;
import com.hastane.repository.DoctorRepository;
import com.hastane.repository.PatientRepository;
import com.hastane.repository.StaffRepository;
import com.hastane.repository.UserRepository;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntFunction;

/** Giriş, çıkış, şifre ve iletişim bilgisi işlemleri. */
public class AuthService {

    private final UserRepository users;
    private final Map<Role, IntFunction<Optional<? extends User>>> loaders = new EnumMap<>(Role.class);
    private final SessionManager session = SessionManager.getInstance();

    public AuthService(UserRepository users, PatientRepository patients, DoctorRepository doctors, StaffRepository staff) {
        this.users = users;
        loaders.put(Role.PATIENT, patients::findById);
        loaders.put(Role.DOCTOR, doctors::findById);
        loaders.put(Role.STAFF, staff::findById);
    }

    /** Kullanıcı adı, e-posta veya hasta numarası + şifre ile giriş. */
    public User login(String login, String password) {
        Validator.required(login, "Kullanıcı adı / e-posta / hasta no");
        Validator.required(password, "Şifre");
        User u = users.findByLogin(login.trim())
                .filter(x -> PasswordHasher.matches(password, x.getPasswordHash()))
                .orElseThrow(() -> new ValidationException("Giriş bilgileri hatalı. Lütfen tekrar deneyiniz."));
        if (!u.canLogin()) {
            throw new ValidationException("Hesabınız pasif durumdadır. Lütfen hastane personeline başvurunuz.");
        }
        User full = loaders.get(u.getRole()).apply(u.getId())
                .orElseThrow(() -> new ValidationException("Kullanıcının rol kaydı bulunamadı."));
        session.start(full);
        return full;
    }

    public void logout() {
        session.end();
    }

    public void changePassword(String oldPassword, String newPassword, String confirm) {
        User u = session.requireLoggedIn();
        if (!PasswordHasher.matches(oldPassword, u.getPasswordHash())) {
            throw new ValidationException("Mevcut şifre hatalı.");
        }
        Validator.password(newPassword);
        if (!newPassword.equals(confirm)) {
            throw new ValidationException("Yeni şifre ile tekrarı eşleşmiyor.");
        }
        String hash = PasswordHasher.hash(newPassword);
        users.updatePassword(u.getId(), hash);
        u.setPasswordHash(hash);
    }

    /** Oturumdaki kullanıcının kendi e-posta ve telefon bilgisini günceller. */
    public void updateOwnContact(String email, String phone) {
        User u = session.requireLoggedIn();
        String e = Validator.email(email, false);
        String p = Validator.phone(phone);
        if (e != null && users.emailExists(e, u.getId())) {
            throw new ValidationException("Bu e-posta adresi başka bir kullanıcı tarafından kullanılıyor.");
        }
        users.updateContact(u.getId(), e, p);
        u.setEmail(e);
        u.setPhone(p);
    }
}
