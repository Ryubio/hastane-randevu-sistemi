package com.hastane.observer;

import com.hastane.repository.AuditLogRepository;

/** Somut gözlemci: her randevu olayını sistem kaydına (audit_log) yazar. */
public class AuditLogObserver implements AppointmentObserver {

    private final AuditLogRepository repository;

    public AuditLogObserver(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Override
    public void onAppointmentEvent(AppointmentEvent event) {
        var a = event.appointment();
        String desc = String.format("#%d %s %s %s | %s -> %s [%s]%s",
                a.getId(), a.getDate(), a.getStartTime(), a.getDoctorName(),
                NotificationObserver.actorLabel(event.actor()), a.getPatientName(),
                a.getStatus().getLabel(),
                event.detail() == null || event.detail().isBlank() ? "" : " " + event.detail());
        repository.log(a.getId(), event.type().name(),
                event.actor() == null ? null : event.actor().getId(), desc);
    }
}
