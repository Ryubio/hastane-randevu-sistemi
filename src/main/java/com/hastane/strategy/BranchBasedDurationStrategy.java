package com.hastane.strategy;

import com.hastane.model.Branch;
import com.hastane.model.Doctor;

/** Branşa tanımlı süre; tanımlı değilse varsayılan süre. */
public class BranchBasedDurationStrategy implements SlotDurationStrategy {

    private final int defaultMinutes;

    public BranchBasedDurationStrategy(int defaultMinutes) {
        this.defaultMinutes = defaultMinutes;
    }

    @Override
    public int durationMinutes(Doctor doctor, Branch branch) {
        return branch != null && branch.getSlotMinutes() != null ? branch.getSlotMinutes() : defaultMinutes;
    }

    @Override
    public DurationMode mode() {
        return DurationMode.BRANCH;
    }
}
