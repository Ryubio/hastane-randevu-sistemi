package com.hastane.observer;

import com.hastane.model.Appointment;
import com.hastane.model.User;

/** Gözlemcilere iletilen olay nesnesi. */
public record AppointmentEvent(AppointmentEventType type, Appointment appointment, User actor, String detail) {
}
