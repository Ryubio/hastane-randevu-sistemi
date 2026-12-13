package com.hastane.state;

import com.hastane.model.Appointment;
import com.hastane.model.AppointmentAction;
import com.hastane.model.AppointmentStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Set;

/** Planlandı: henüz gerçekleşmemiş, aktif randevu. */
public class ScheduledState extends AppointmentState {

    /** Hasta, randevu saatinden en fazla bu kadar dakika önce "geldi" olarak işaretlenebilir. */
    static final int EARLY_ARRIVAL_MINUTES = 30;

    @Override
    public AppointmentStatus getStatus() {
        return AppointmentStatus.SCHEDULED;
    }

    @Override
    public Set<AppointmentAction> allowedActions(Appointment a, LocalDateTime now) {
        Set<AppointmentAction> actions = EnumSet.noneOf(AppointmentAction.class);
        LocalDateTime start = a.getStartDateTime();
        if (now.isBefore(start)) {
            actions.add(AppointmentAction.CANCEL);
            actions.add(AppointmentAction.RESCHEDULE);
        }
        if (!now.isBefore(start.minusMinutes(EARLY_ARRIVAL_MINUTES))) {
            actions.add(AppointmentAction.MARK_ARRIVED);
        }
        if (!now.isBefore(start)) {
            actions.add(AppointmentAction.MARK_NO_SHOW);
        }
        return actions;
    }

    @Override
    public void markArrived(Appointment a, LocalDateTime now) {
        if (now.isBefore(a.getStartDateTime().minusMinutes(EARLY_ARRIVAL_MINUTES))) {
            throw new IllegalStateTransitionException(
                    "Hasta, randevu saatinden en fazla " + EARLY_ARRIVAL_MINUTES + " dakika önce 'Geldi' olarak işaretlenebilir.");
        }
        a.changeState(AppointmentStates.of(AppointmentStatus.ARRIVED));
    }

    @Override
    public void markNoShow(Appointment a, LocalDateTime now) {
        if (now.isBefore(a.getStartDateTime())) {
            throw new IllegalStateTransitionException("Randevu saati gelmeden hasta 'Gelmedi' olarak işaretlenemez.");
        }
        a.changeState(AppointmentStates.of(AppointmentStatus.NO_SHOW));
    }

    @Override
    public void cancel(Appointment a, LocalDateTime now) {
        if (!now.isBefore(a.getStartDateTime())) {
            throw new IllegalStateTransitionException("Saati geçmiş bir randevu iptal edilemez.");
        }
        a.changeState(AppointmentStates.of(AppointmentStatus.CANCELLED));
    }

    @Override
    public void reschedule(Appointment a, LocalDate date, LocalTime start, LocalTime end, LocalDateTime now) {
        if (!now.isBefore(a.getStartDateTime())) {
            throw new IllegalStateTransitionException("Saati geçmiş bir randevunun saati değiştirilemez.");
        }
        if (!now.isBefore(LocalDateTime.of(date, start))) {
            throw new IllegalStateTransitionException("Randevu geçmiş bir tarih/saate taşınamaz.");
        }
        a.moveTo(date, start, end); // durum değişmez: Planlandı olarak kalır
    }
}
