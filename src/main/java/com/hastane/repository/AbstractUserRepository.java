package com.hastane.repository;

import com.hastane.factory.UserFactory;
import com.hastane.model.Role;
import com.hastane.model.User;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Kullanıcı türleri için ortak repository: önce {@code users} tablosuna ortak alanlar,
 * ardından role özgü tabloya ({@code patients}, {@code doctors}, {@code staff}) ayrıntılar yazılır.
 */
public abstract class AbstractUserRepository<T extends User> extends AbstractRepository<T> {

    protected abstract Role role();

    protected abstract void insertDetails(T user) throws SQLException;

    protected abstract void updateDetails(T user) throws SQLException;

    protected abstract void mapDetails(T user, ResultSet rs) throws SQLException;

    @Override
    protected String idColumn() {
        return "u.id";
    }

    @Override
    protected String deleteSql() {
        return "DELETE FROM users WHERE id = ?";
    }

    @Override
    protected String defaultOrderBy() {
        return "ORDER BY u.first_name, u.last_name";
    }

    @Override
    @SuppressWarnings("unchecked")
    protected final T mapRow(ResultSet rs) throws SQLException {
        T user = (T) UserFactory.create(role());
        UserRepository.mapCommon(user, rs);
        mapDetails(user, rs);
        return user;
    }

    @Override
    protected final int insert(T u) throws SQLException {
        int id = JdbcHelper.insert(
                "INSERT INTO users (username, password_hash, role, first_name, last_name, email, phone, active) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                u.getUsername(), u.getPasswordHash(), role(), u.getFirstName(), u.getLastName(),
                blankToNull(u.getEmail()), u.getPhone(), u.isActive());
        u.setId(id);
        insertDetails(u);
        return id;
    }

    @Override
    protected final void update(T u) throws SQLException {
        JdbcHelper.execute("UPDATE users SET username = ?, first_name = ?, last_name = ?, email = ?, phone = ?, "
                        + "active = ? WHERE id = ?",
                u.getUsername(), u.getFirstName(), u.getLastName(), blankToNull(u.getEmail()), u.getPhone(),
                u.isActive(), u.getId());
        updateDetails(u);
    }

    static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
