package com.hastane.observer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * OBSERVER deseni - Subject (yayıncı).
 * <p>
 * Randevu oluşturma, iptal, saat güncelleme ve durum değişikliği gerçekleştiğinde
 * AppointmentService bu nesne üzerinden olayı yayınlar. Bildirim kaydı oluşturma,
 * sistem kaydı (audit log) tutma ve açık ekranların tablolarını yenileme işleri
 * birbirinden habersiz gözlemciler tarafından yapılır.
 * <p>
 * Desen kullanılmasaydı: AppointmentService; NotificationRepository, AuditLogRepository
 * ve tüm Swing panellerine doğrudan bağımlı olurdu. Yeni bir tepki (ör. e-posta gönderimi)
 * eklemek servis kodunu değiştirmeyi gerektirirdi.
 */
public class AppointmentEventPublisher {

    private final List<AppointmentObserver> observers = new CopyOnWriteArrayList<>();

    public void subscribe(AppointmentObserver observer) {
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void unsubscribe(AppointmentObserver observer) {
        observers.remove(observer);
    }

    public void publish(AppointmentEvent event) {
        for (AppointmentObserver o : observers) {
            o.onAppointmentEvent(event);
        }
    }

    public int observerCount() {
        return observers.size();
    }
}
