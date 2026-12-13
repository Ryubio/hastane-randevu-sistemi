package com.hastane.service;

import com.hastane.model.User;
import com.hastane.repository.UserRepository;

/** Hasta ve doktor kayıtlarında ortak kullanıcı alanı doğrulaması. */
final class UserValidation {

    private UserValidation() {
    }

    static void validateCommon(User u, UserRepository users, boolean emailRequired) {
        u.setFirstName(Validator.name(u.getFirstName(), "Ad"));
        u.setLastName(Validator.name(u.getLastName(), "Soyad"));
        u.setUsername(Validator.username(u.getUsername()));
        u.setEmail(Validator.email(u.getEmail(), emailRequired));
        u.setPhone(Validator.phone(u.getPhone()));
        if (users.usernameExists(u.getUsername(), u.getId())) {
            throw new ValidationException("Bu kullanıcı adı zaten kullanılıyor.");
        }
        if (u.getEmail() != null && users.emailExists(u.getEmail(), u.getId())) {
            throw new ValidationException("Bu e-posta adresi başka bir kullanıcı tarafından kullanılıyor.");
        }
    }
}
