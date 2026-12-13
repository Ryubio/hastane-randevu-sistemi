package com.hastane.model;

/** Randevu olaylarının sistem kaydı (audit log) satırı. */
public record AuditEntry(int id, Integer appointmentId, String eventType, String actor,
                         String description, String createdAt) {
}
