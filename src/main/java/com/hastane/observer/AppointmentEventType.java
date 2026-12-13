package com.hastane.observer;

public enum AppointmentEventType {
    CREATED("Randevu oluşturuldu"),
    RESCHEDULED("Randevu saati güncellendi"),
    CANCELLED("Randevu iptal edildi"),
    STATUS_CHANGED("Randevu durumu değişti"),
    NOTE_UPDATED("Muayene notu güncellendi");

    private final String label;

    AppointmentEventType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
