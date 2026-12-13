package com.hastane.strategy;

import com.hastane.model.Branch;
import com.hastane.model.Doctor;

/**
 * STRATEGY deseni (ek desen #1).
 * <p>
 * Yönergeye göre randevu süreleri "sabit olarak tanımlanabilir veya doktor/branş bazında
 * yapılandırılabilir". Süre hesaplama algoritması bu arayüzün arkasına alınmıştır;
 * personel Ayarlar ekranından yöntemi değiştirdiğinde uygun saat hesaplayan kod
 * (ScheduleService) hiç değişmeden yeni stratejiyle çalışır.
 */
public interface SlotDurationStrategy {

    /** Verilen doktor için bir randevunun süresini (dakika) döndürür. */
    int durationMinutes(Doctor doctor, Branch branch);

    DurationMode mode();
}
