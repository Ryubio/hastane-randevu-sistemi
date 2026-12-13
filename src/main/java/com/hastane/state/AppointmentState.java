package com.hastane.state;

import com.hastane.model.Appointment;
import com.hastane.model.AppointmentAction;
import com.hastane.model.AppointmentStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Set;

/**
 * STATE deseni - ABSTRACT CLASS #2.
 * <p>
 * Randevunun her durumu (Planlandı, Geldi, Tamamlandı, Gelmedi, İptal) bu sınıftan türeyen
 * ayrı bir sınıftır. Varsayılan olarak tüm işlemler "bu durumda yapılamaz" hatası verir;
 * her alt sınıf yalnızca kendi durumunda geçerli olan geçişleri override eder.
 * <p>
 * Desen kullanılmasaydı: AppointmentService içinde her işlem için
 * {@code if (status == SCHEDULED) ... else if (status == ARRIVED) ...} blokları
 * çoğalacak, yeni bir durum eklemek tüm bu blokları değiştirmeyi gerektirecekti
 * (Açık/Kapalı ilkesinin ihlali).
 */
public abstract class AppointmentState {

    public abstract AppointmentStatus getStatus();

    /** Bu durumdaki randevu doktorun takviminde saati meşgul eder mi? */
    public boolean occupiesSlot() {
        return true;
    }

    /** Arayüzde hangi butonların aktif olacağını belirler. */
    public Set<AppointmentAction> allowedActions(Appointment a, LocalDateTime now) {
        return EnumSet.noneOf(AppointmentAction.class);
    }

    public void markArrived(Appointment a, LocalDateTime now) {
        throw illegal(AppointmentAction.MARK_ARRIVED);
    }

    public void markNoShow(Appointment a, LocalDateTime now) {
        throw illegal(AppointmentAction.MARK_NO_SHOW);
    }

    public void complete(Appointment a, LocalDateTime now) {
        throw illegal(AppointmentAction.COMPLETE);
    }

    public void cancel(Appointment a, LocalDateTime now) {
        throw illegal(AppointmentAction.CANCEL);
    }

    public void reschedule(Appointment a, LocalDate date, LocalTime start, LocalTime end, LocalDateTime now) {
        throw illegal(AppointmentAction.RESCHEDULE);
    }

    protected IllegalStateTransitionException illegal(AppointmentAction action) {
        return new IllegalStateTransitionException(String.format(
                "'%s' durumundaki randevu için '%s' işlemi yapılamaz.",
                getStatus().getLabel(), action.getLabel()));
    }

    @Override
    public String toString() {
        return getStatus().getLabel();
    }
}
