package com.hastane.state;

import com.hastane.model.AppointmentStatus;

/** İptal: son durum; saati boşa çıkarır, böylece başka hasta o saati alabilir. */
public class CancelledState extends AppointmentState {

    @Override
    public AppointmentStatus getStatus() {
        return AppointmentStatus.CANCELLED;
    }

    @Override
    public boolean occupiesSlot() {
        return false;
    }
}
