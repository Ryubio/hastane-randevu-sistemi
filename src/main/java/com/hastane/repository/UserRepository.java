package com.hastane.repository;

import com.hastane.factory.UserFactory;
import com.hastane.model.Role;
import com.hastane.model.User;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** Role bağımsız kullanıcı işlemleri (giriş, benzersizlik kontrolü, şifre). */
public class UserRepository {

    static void mapCommon(User u, ResultSet rs) throws SQLException {
        u.setId(rs.getInt("id"));
        u.setUsername(rs.getString("username"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setFirstName(rs.getString("first_name"));
        u.setLastName(rs.getString("last_name"));
        u.setEmail(rs.getString("email"));
        u.setPhone(rs.getString("phone"));
        u.setActive(rs.getInt("active") == 1);
    }

    /** Kullanıcı adı, e-posta veya hasta numarası ile kullanıcıyı bulur (rolü fabrikayla belirlenir). */
    public Optional<User> findByLogin(String login) {
        return JdbcHelper.queryOne(
                "SELECT u.* FROM users u LEFT JOIN patients p ON p.user_id = u.id "
                        + "WHERE lower(u.username) = lower(?) OR lower(u.email) = lower(?) OR upper(p.patient_no) = upper(?)",
                rs -> {
                    User u = UserFactory.create(Role.valueOf(rs.getString("role")));
                    mapCommon(u, rs);
                    return u;
                }, login, login, login);
    }

    public boolean usernameExists(String username, Integer excludeId) {
        return JdbcHelper.count("SELECT COUNT(*) FROM users WHERE lower(username) = lower(?) AND id <> ?",
                username, excludeId == null ? -1 : excludeId) > 0;
    }

    public boolean emailExists(String email, Integer excludeId) {
        return JdbcHelper.count("SELECT COUNT(*) FROM users WHERE lower(email) = lower(?) AND id <> ?",
                email, excludeId == null ? -1 : excludeId) > 0;
    }

    public void updatePassword(int userId, String hash) {
        JdbcHelper.execute("UPDATE users SET password_hash = ? WHERE id = ?", hash, userId);
    }

    public void updateContact(int userId, String email, String phone) {
        JdbcHelper.execute("UPDATE users SET email = ?, phone = ? WHERE id = ?", email, phone, userId);
    }

    public long countByRole(Role role) {
        return JdbcHelper.count("SELECT COUNT(*) FROM users WHERE role = ?", role);
    }
}
