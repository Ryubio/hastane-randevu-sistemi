package com.hastane.model;

public enum AppointmentStatus {
    SCHEDULED("Planlandı"),
    ARRIVED("Geldi"),
    COMPLETED("Tamamlandı"),
    NO_SHOW("Gelmedi"),
    CANCELLED("İptal");

    private final String label;

    AppointmentStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
