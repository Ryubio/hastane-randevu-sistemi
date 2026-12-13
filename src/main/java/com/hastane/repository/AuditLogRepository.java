package com.hastane.repository;

import com.hastane.model.AuditEntry;

import java.util.List;

public class AuditLogRepository {

    public void log(Integer appointmentId, String eventType, Integer actorId, String description) {
        JdbcHelper.execute("INSERT INTO audit_log (appointment_id, event_type, actor_user_id, description) VALUES (?, ?, ?, ?)",
                appointmentId, eventType, actorId, description);
    }

    public List<AuditEntry> findRecent(int limit) {
        return JdbcHelper.query("SELECT l.*, COALESCE(u.first_name || ' ' || u.last_name, 'Sistem') AS actor "
                        + "FROM audit_log l LEFT JOIN users u ON u.id = l.actor_user_id ORDER BY l.id DESC LIMIT ?",
                rs -> new AuditEntry(rs.getInt("id"), JdbcHelper.nullableInt(rs, "appointment_id"),
                        rs.getString("event_type"), rs.getString("actor"), rs.getString("description"),
                        rs.getString("created_at")), limit);
    }
}
