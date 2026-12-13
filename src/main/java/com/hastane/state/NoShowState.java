package com.hastane.state;

import com.hastane.model.AppointmentStatus;

/** Gelmedi: son durum, hiçbir geçişe izin verilmez. */
public class NoShowState extends AppointmentState {

    @Override
    public AppointmentStatus getStatus() {
        return AppointmentStatus.NO_SHOW;
    }
}
