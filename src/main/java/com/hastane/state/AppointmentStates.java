package com.hastane.state;

import com.hastane.model.AppointmentStatus;

import java.util.EnumMap;
import java.util.Map;

/**
 * Durum nesneleri durumsuz (stateless) olduğundan her durum için tek bir örnek paylaşılır.
 * Veritabanındaki durum metnini ilgili State nesnesine çevirmek için de kullanılır.
 */
public final class AppointmentStates {

    private static final Map<AppointmentStatus, AppointmentState> STATES = new EnumMap<>(AppointmentStatus.class);

    static {
        register(new ScheduledState());
        register(new ArrivedState());
        register(new CompletedState());
        register(new NoShowState());
        register(new CancelledState());
    }

    private AppointmentStates() {
    }

    private static void register(AppointmentState s) {
        STATES.put(s.getStatus(), s);
    }

    public static AppointmentState of(AppointmentStatus status) {
        return STATES.get(status);
    }
}
