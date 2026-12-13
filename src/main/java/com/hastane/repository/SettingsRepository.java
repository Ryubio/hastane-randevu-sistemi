package com.hastane.repository;

import java.util.Optional;

/** Anahtar-değer biçimindeki sistem ayarları. */
public class SettingsRepository {

    public Optional<String> get(String key) {
        return JdbcHelper.queryOne("SELECT value FROM settings WHERE key = ?", rs -> rs.getString(1), key);
    }

    public void put(String key, String value) {
        JdbcHelper.execute("INSERT INTO settings (key, value) VALUES (?, ?) "
                + "ON CONFLICT(key) DO UPDATE SET value = excluded.value", key, value);
    }
}
