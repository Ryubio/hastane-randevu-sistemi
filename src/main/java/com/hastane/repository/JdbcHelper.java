package com.hastane.repository;

import com.hastane.db.DataAccessException;
import com.hastane.db.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** PreparedStatement işlemleri için ortak yardımcılar (SQL injection'a karşı parametre bağlama). */
public final class JdbcHelper {

    private JdbcHelper() {
    }

    @FunctionalInterface
    public interface RowMapper<R> {
        R map(ResultSet rs) throws SQLException;
    }

    static Connection conn() {
        return DatabaseManager.getInstance().getConnection();
    }

    public static void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object p = params[i];
            int idx = i + 1;
            if (p == null) {
                ps.setObject(idx, null);
            } else if (p instanceof LocalDate || p instanceof LocalTime) {
                ps.setString(idx, p.toString());
            } else if (p instanceof Boolean b) {
                ps.setInt(idx, b ? 1 : 0);
            } else if (p instanceof Enum<?> e) {
                ps.setString(idx, e.name());
            } else {
                ps.setObject(idx, p);
            }
        }
    }

    public static <R> List<R> query(String sql, RowMapper<R> mapper, Object... params) {
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<R> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapper.map(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Sorgu hatası: " + e.getMessage(), e);
        }
    }

    public static <R> Optional<R> queryOne(String sql, RowMapper<R> mapper, Object... params) {
        List<R> list = query(sql, mapper, params);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public static long count(String sql, Object... params) {
        return queryOne(sql, rs -> rs.getLong(1), params).orElse(0L);
    }

    public static int execute(String sql, Object... params) {
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Güncelleme hatası: " + e.getMessage(), e);
        }
    }

    /** INSERT çalıştırır ve oluşan satırın id değerini döndürür. */
    public static int insert(String sql, Object... params) {
        execute(sql, params);
        try (Statement st = conn().createStatement();
             ResultSet rs = st.executeQuery("SELECT last_insert_rowid()")) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new DataAccessException("Kayıt id alınamadı: " + e.getMessage(), e);
        }
    }

    public static LocalDate date(ResultSet rs, String col) throws SQLException {
        String v = rs.getString(col);
        return v == null || v.isBlank() ? null : LocalDate.parse(v);
    }

    public static LocalTime time(ResultSet rs, String col) throws SQLException {
        String v = rs.getString(col);
        return v == null ? null : LocalTime.parse(v);
    }

    public static Integer nullableInt(ResultSet rs, String col) throws SQLException {
        int v = rs.getInt(col);
        return rs.wasNull() ? null : v;
    }
}
