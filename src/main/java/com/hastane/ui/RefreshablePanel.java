package com.hastane.ui;

import com.hastane.AppContext;
import com.hastane.observer.AppointmentEvent;
import com.hastane.observer.AppointmentObserver;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;

/**
 * ABSTRACT CLASS #4 - Randevu verisi gösteren tüm sekmelerin ortak tabanı.
 * <p>
 * Aynı zamanda bir OBSERVER'dır: randevu olayı yayınlandığında, açık olan tüm sekmeler
 * (ör. personel randevu listesi, doktor takvimi) kendi verisini yeniden yükler.
 * Alt sınıflar yalnızca {@link #refresh()} metodunu tanımlar.
 */
public abstract class RefreshablePanel extends JPanel implements AppointmentObserver {

    protected final AppContext ctx;

    protected RefreshablePanel(AppContext ctx) {
        super(new BorderLayout(8, 8));
        this.ctx = ctx;
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
    }

    /** Panel verisini veritabanından yeniden yükler. */
    public abstract void refresh();

    /** Panel randevu olaylarını dinlemeli mi? (varsayılan: evet) */
    public boolean listensAppointmentEvents() {
        return true;
    }

    @Override
    public void onAppointmentEvent(AppointmentEvent event) {
        SwingUtilities.invokeLater(() -> UiUtil.run(this, this::refresh));
    }
}
