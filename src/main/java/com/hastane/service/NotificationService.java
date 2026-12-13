package com.hastane.service;

import com.hastane.model.Notification;
import com.hastane.model.User;
import com.hastane.repository.NotificationRepository;

import java.util.List;

public class NotificationService {

    private final NotificationRepository repo;
    private final SessionManager session = SessionManager.getInstance();

    public NotificationService(NotificationRepository repo) {
        this.repo = repo;
    }

    public List<Notification> listMine() {
        User u = session.requireLoggedIn();
        return repo.findByUser(u.getId());
    }

    public long unreadCount() {
        User u = session.requireLoggedIn();
        return repo.countUnread(u.getId());
    }

    public void markAllRead() {
        User u = session.requireLoggedIn();
        repo.markAllRead(u.getId());
    }
}
