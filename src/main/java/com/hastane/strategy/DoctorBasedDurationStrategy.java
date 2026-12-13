package com.hastane.strategy;

import com.hastane.model.Branch;
import com.hastane.model.Doctor;

/** Doktora tanımlı süre; yoksa branş süresi; o da yoksa varsayılan süre. */
public class DoctorBasedDurationStrategy implements SlotDurationStrategy {

    private final BranchBasedDurationStrategy fallback;

    public DoctorBasedDurationStrategy(int defaultMinutes) {
        this.fallback = new BranchBasedDurationStrategy(defaultMinutes);
    }

    @Override
    public int durationMinutes(Doctor doctor, Branch branch) {
        return doctor.getSlotMinutes() != null ? doctor.getSlotMinutes() : fallback.durationMinutes(doctor, branch);
    }

    @Override
    public DurationMode mode() {
        return DurationMode.DOCTOR;
    }
}
