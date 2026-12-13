package com.hastane.observer;

/** OBSERVER deseni - gözlemci arayüzü. */
public interface AppointmentObserver {
    void onAppointmentEvent(AppointmentEvent event);
}
