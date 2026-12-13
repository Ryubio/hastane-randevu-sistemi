package com.hastane.state;

import com.hastane.model.Appointment;
import com.hastane.model.AppointmentAction;
import com.hastane.model.AppointmentStatus;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Set;

/** Geldi: hasta hastaneye geldi, muayene bekliyor/sürüyor. */
public class ArrivedState extends AppointmentState {

    @Override
    public AppointmentStatus getStatus() {
        return AppointmentStatus.ARRIVED;
    }

    @Override
    public Set<AppointmentAction> allowedActions(Appointment a, LocalDateTime now) {
        return EnumSet.of(AppointmentAction.COMPLETE);
    }

    @Override
    public void complete(Appointment a, LocalDateTime now) {
        a.changeState(AppointmentStates.of(AppointmentStatus.COMPLETED));
    }
}
