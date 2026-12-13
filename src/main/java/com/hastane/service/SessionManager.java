package com.hastane.service;

import com.hastane.model.Role;
import com.hastane.model.User;

import java.util.Arrays;

/**
 * SINGLETON deseni (ikinci kullanım).
 * <p>
 * Oturum açmış kullanıcı tüm uygulama için tektir. Servisler rol bazlı yetki kontrolünü
 * bu tek örnek üzerinden yapar; böylece her ekrana/servise kullanıcı nesnesini parametre
 * olarak taşımak ve farklı yerlerde farklı "aktif kullanıcı" kopyaları oluşması engellenir.
 */
public final class SessionManager {

    private static final SessionManager INSTANCE = new SessionManager();

    private User currentUser;

    private SessionManager() {
    }

    public static SessionManager getInstance() {
        return INSTANCE;
    }

    public void start(User user) {
        this.currentUser = user;
    }

    public void end() {
        this.currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public User requireLoggedIn() {
        if (currentUser == null) {
            throw new AuthorizationException("Bu işlem için giriş yapmalısınız.");
        }
        return currentUser;
    }

    /** Oturumdaki kullanıcının verilen rollerden birine sahip olmasını zorunlu kılar. */
    public User requireRole(Role... roles) {
        User u = requireLoggedIn();
        if (Arrays.stream(roles).noneMatch(u::hasRole)) {
            throw new AuthorizationException("Bu işlem için yetkiniz yok (" + u.getRole().getLabel() + ").");
        }
        return u;
    }

    public boolean isCurrentUser(int userId) {
        return currentUser != null && currentUser.getId() == userId;
    }

    public boolean hasRole(Role role) {
        return currentUser != null && currentUser.hasRole(role);
    }
}
