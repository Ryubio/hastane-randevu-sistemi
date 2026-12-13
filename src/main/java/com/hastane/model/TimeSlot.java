package com.hastane.model;

import java.time.LocalTime;

/** Randevu alınabilecek boş zaman aralığı. */
public record TimeSlot(LocalTime start, LocalTime end) {

    public boolean overlaps(LocalTime otherStart, LocalTime otherEnd) {
        return start.isBefore(otherEnd) && otherStart.isBefore(end);
    }

    @Override
    public String toString() {
        return start + " - " + end;
    }
}
