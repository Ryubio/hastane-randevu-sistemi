package com.hastane.model;

/** Randevu üzerinde yapılabilecek, duruma (State) bağlı işlemler. */
public enum AppointmentAction {
    MARK_ARRIVED("Geldi olarak işaretle"),
    MARK_NO_SHOW("Gelmedi olarak işaretle"),
    COMPLETE("Tamamla"),
    CANCEL("İptal et"),
    RESCHEDULE("Saatini güncelle");

    private final String label;

    AppointmentAction(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
