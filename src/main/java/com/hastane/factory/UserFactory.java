package com.hastane.factory;

import com.hastane.model.Doctor;
import com.hastane.model.Patient;
import com.hastane.model.Role;
import com.hastane.model.Staff;
import com.hastane.model.User;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * FACTORY deseni (Simple Factory / Factory Method).
 * <p>
 * Kullanıcılar veritabanında tek bir {@code users} tablosunda {@code role} sütunuyla tutulur.
 * Bir satır okunduğunda (giriş, listeleme) ya da yeni kayıt formu açıldığında hangi somut
 * sınıfın ({@link Patient}, {@link Doctor}, {@link Staff}) oluşturulacağına bu fabrika karar verir.
 * İstemci kod yalnızca {@link User} soyutlamasını bilir; yeni bir rol eklemek için yalnızca
 * buraya bir kayıt eklemek yeterlidir.
 */
public final class UserFactory {

    private static final Map<Role, Supplier<? extends User>> CREATORS = new EnumMap<>(Role.class);

    static {
        CREATORS.put(Role.PATIENT, Patient::new);
        CREATORS.put(Role.DOCTOR, Doctor::new);
        CREATORS.put(Role.STAFF, Staff::new);
    }

    private UserFactory() {
    }

    public static User create(Role role) {
        Supplier<? extends User> creator = CREATORS.get(role);
        if (creator == null) {
            throw new IllegalArgumentException("Desteklenmeyen rol: " + role);
        }
        return creator.get();
    }

    /** Ortak alanları doldurulmuş bir kullanıcı oluşturur. */
    public static User create(Role role, String username, String firstName, String lastName,
                              String email, String phone) {
        User u = create(role);
        u.setUsername(username);
        u.setFirstName(firstName);
        u.setLastName(lastName);
        u.setEmail(email);
        u.setPhone(phone);
        return u;
    }
}
