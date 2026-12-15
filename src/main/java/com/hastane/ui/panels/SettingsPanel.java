package com.hastane.ui.panels;

import com.hastane.AppContext;
import com.hastane.strategy.DurationMode;
import com.hastane.ui.FormBuilder;
import com.hastane.ui.RefreshablePanel;
import com.hastane.ui.UiUtil;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;

/** Personel: randevu süresi stratejisi ve randevu kuralları ayarları. */
public class SettingsPanel extends RefreshablePanel {

    private final JComboBox<DurationMode> mode = new JComboBox<>(DurationMode.values());
    private final JSpinner defaultMinutes = new JSpinner(new SpinnerNumberModel(20, 5, 120, 5));
    private final JSpinner maxActive = new JSpinner(new SpinnerNumberModel(5, 1, 20, 1));

    public SettingsPanel(AppContext ctx) {
        super(ctx);
        JButton save = UiUtil.button("Kaydet", UiUtil.PRIMARY);
        save.addActionListener(e -> {
            if (UiUtil.run(this, () -> ctx.settings.update((DurationMode) mode.getSelectedItem(),
                    (Integer) defaultMinutes.getValue(), (Integer) maxActive.getValue()))) {
                UiUtil.info(this, "Ayarlar kaydedildi. Yeni randevularda uygulanacaktır.");
            }
        });
        JPanel form = new FormBuilder()
                .add("Randevu süresi yöntemi:", mode)
                .add("Varsayılan randevu süresi (dk):", defaultMinutes)
                .add("Hasta başına en fazla aktif randevu:", maxActive)
                .build();
        JPanel center = new JPanel(new BorderLayout());
        center.add(form, BorderLayout.NORTH);
        center.add(UiUtil.hint("<html><br>• <b>Sabit</b>: tüm doktorlar varsayılan süreyi kullanır.<br>"
                + "• <b>Branş bazında</b>: branşa tanımlı süre, yoksa varsayılan.<br>"
                + "• <b>Doktor bazında</b>: doktora tanımlı süre, yoksa branş, o da yoksa varsayılan.<br>"
                + "Mevcut randevuların süresi değişmez.</html>"), BorderLayout.CENTER);
        add(UiUtil.title("Sistem Ayarları"), BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
        add(UiUtil.row(save), BorderLayout.SOUTH);
    }

    @Override
    public boolean listensAppointmentEvents() {
        return false;
    }

    @Override
    public void refresh() {
        mode.setSelectedItem(ctx.settings.getDurationMode());
        defaultMinutes.setValue(ctx.settings.getDefaultMinutes());
        maxActive.setValue(ctx.settings.getMaxActivePerPatient());
    }
}
