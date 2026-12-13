package com.hastane.service;

import com.hastane.model.Doctor;

/** Personel ekranındaki doktor yoğunluk satırı. */
public record DoctorWorkload(Doctor doctor, double weeklyHours, int capacity, int total,
                             int completed, int noShow, int cancelled) {

    public int occupancyPercent() {
        return capacity == 0 ? 0 : (int) Math.round(100.0 * total / capacity);
    }
}
