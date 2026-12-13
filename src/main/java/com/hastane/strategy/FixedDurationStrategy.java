package com.hastane.strategy;

import com.hastane.model.Branch;
import com.hastane.model.Doctor;

/** Tüm randevular için aynı süre. */
public class FixedDurationStrategy implements SlotDurationStrategy {

    private final int minutes;

    public FixedDurationStrategy(int minutes) {
        this.minutes = minutes;
    }

    @Override
    public int durationMinutes(Doctor doctor, Branch branch) {
        return minutes;
    }

    @Override
    public DurationMode mode() {
        return DurationMode.FIXED;
    }
}
