package com.hastane.model;

/**
 * ABSTRACT CLASS #1 - Sistemdeki tüm kullanıcıların ortak özellik ve davranışları.
 * <p>
 * Hasta, doktor ve personel; kimlik doğrulama bilgileri (kullanıcı adı, şifre özeti),
 * iletişim bilgileri ve aktiflik durumu gibi ortak alanları paylaşır. Rol'e özgü
 * davranışlar (rol bilgisi, ekranda görünen ad, profilde düzenlenebilir alanlar)
 * alt sınıflarda tanımlanır. Böylece kimlik doğrulama ve oturum yönetimi
 * {@code User} soyutlaması üzerinden somut türden bağımsız çalışır.
 */
public abstract class User implements Entity {

    private Integer id;
    private String username;
    private String passwordHash;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private boolean active = true;

    /** Kullanıcının rolü; rol bazlı yetkilendirmenin temelidir. */
    public abstract Role getRole();

    /** Ekranlarda kullanılacak, role uygun görünen ad (ör. "Dr. Ayşe Yılmaz"). */
    public abstract String getDisplayName();

    /** Kullanıcının kendi profilinde ek olarak gösterilecek role özgü özet bilgi. */
    public abstract String getProfileSummary();

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public boolean canLogin() {
        return active;
    }

    public boolean hasRole(Role role) {
        return getRole() == role;
    }

    @Override
    public Integer getId() {
        return id;
    }

    @Override
    public void setId(Integer id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return getDisplayName();
    }
}
