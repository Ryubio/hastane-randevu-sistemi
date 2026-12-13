package com.hastane.state;

import com.hastane.model.AppointmentStatus;

/** Tamamlandı: son durum, hiçbir geçişe izin verilmez. */
public class CompletedState extends AppointmentState {

    @Override
    public AppointmentStatus getStatus() {
        return AppointmentStatus.COMPLETED;
    }
}
