package com.hastane.repository;

import com.hastane.model.Notification;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class NotificationRepository extends AbstractRepository<Notification> {

    @Override
    protected String baseSelect() {
        return "SELECT * FROM notifications n";
    }

    @Override
    protected String idColumn() {
        return "n.id";
    }

    @Override
    protected String deleteSql() {
        return "DELETE FROM notifications WHERE id = ?";
    }

    @Override
    protected String defaultOrderBy() {
        return "ORDER BY n.id DESC";
    }

    @Override
    protected Notification mapRow(ResultSet rs) throws SQLException {
        Notification n = new Notification(rs.getInt("user_id"), rs.getString("message"));
        n.setId(rs.getInt("id"));
        n.setRead(rs.getInt("is_read") == 1);
        n.setCreatedAt(rs.getString("created_at"));
        return n;
    }

    @Override
    protected int insert(Notification n) {
        return JdbcHelper.insert("INSERT INTO notifications (user_id, message, is_read) VALUES (?, ?, ?)",
                n.getUserId(), n.getMessage(), n.isRead());
    }

    @Override
    protected void update(Notification n) {
        JdbcHelper.execute("UPDATE notifications SET is_read = ? WHERE id = ?", n.isRead(), n.getId());
    }

    public List<Notification> findByUser(int userId) {
        return where("n.user_id = ?", userId);
    }

    public long countUnread(int userId) {
        return JdbcHelper.count("SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = 0", userId);
    }

    public void markAllRead(int userId) {
        JdbcHelper.execute("UPDATE notifications SET is_read = 1 WHERE user_id = ?", userId);
    }
}
