package com.hastane.observer;

import com.hastane.model.Appointment;
import com.hastane.model.Notification;
import com.hastane.model.User;
import com.hastane.repository.NotificationRepository;

import java.time.format.DateTimeFormatter;

/**
 * Somut gözlemci: randevu olaylarında ilgili hasta ve doktora bildirim kaydı oluşturur.
 * İşlemi yapan kişinin kendisine bildirim gönderilmez.
 */
public class NotificationObserver implements AppointmentObserver {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private final NotificationRepository repository;

    public NotificationObserver(NotificationRepository repository) {
        this.repository = repository;
    }

    @Override
    public void onAppointmentEvent(AppointmentEvent event) {
        Appointment a = event.appointment();
        String when = a.getDate().format(DATE) + " " + a.getStartTime();
        String base = String.format("%s: %s - %s (%s)", event.type().getLabel(), when,
                a.getDoctorName(), a.getBranchName());
        if (event.detail() != null && !event.detail().isBlank()) {
            base += " | " + event.detail();
        }
        Integer actorId = event.actor() == null ? null : event.actor().getId();
        notifyUser(a.getPatientId(), actorId, base);
        notifyUser(a.getDoctorId(), actorId, base + " | Hasta: " + a.getPatientName());
    }

    private void notifyUser(int userId, Integer actorId, String message) {
        if (actorId == null || actorId != userId) {
            repository.save(new Notification(userId, message));
        }
    }

    static String actorLabel(User u) {
        return u == null ? "Sistem" : u.getDisplayName();
    }
}
