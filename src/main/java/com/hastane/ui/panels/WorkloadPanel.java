package com.hastane.ui.panels;

import com.hastane.AppContext;
import com.hastane.model.WorkingHour;
import com.hastane.service.DoctorWorkload;
import com.hastane.ui.RefreshablePanel;
import com.hastane.ui.SimpleTableModel;
import com.hastane.ui.UiUtil;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JSpinner;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Personel: doktor çalışma saatleri ve tarih aralığındaki randevu yoğunluğu. */
public class WorkloadPanel extends RefreshablePanel {

    private final JSpinner from = UiUtil.dateSpinner(LocalDate.now().with(DayOfWeek.MONDAY));
    private final JSpinner to = UiUtil.dateSpinner(LocalDate.now().with(DayOfWeek.SUNDAY));
    private final SimpleTableModel<DoctorWorkload> model = new SimpleTableModel<DoctorWorkload>()
            .col("Doktor", w -> w.doctor().getDisplayName())
            .col("Branş", w -> w.doctor().getBranchName())
            .col("Çalışma Saatleri", this::hoursText)
            .col("Haftalık Saat", w -> String.format("%.1f", w.weeklyHours()))
            .col("Kapasite", DoctorWorkload::capacity)
            .col("Randevu", DoctorWorkload::total)
            .col("Tamamlanan", DoctorWorkload::completed)
            .col("Gelmedi", DoctorWorkload::noShow)
            .col("İptal", DoctorWorkload::cancelled)
            .col("Doluluk", DoctorWorkload::occupancyPercent);
    private final JTable table = new JTable(model);

    public WorkloadPanel(AppContext ctx) {
        super(ctx);
        JButton show = UiUtil.button("Göster", UiUtil.PRIMARY);
        show.addActionListener(e -> UiUtil.run(this, this::refresh));
        table.getColumnModel().getColumn(2).setPreferredWidth(320);
        table.setDefaultRenderer(Integer.class, (t, value, sel, focus, row, col) -> {
            if (t.convertColumnIndexToModel(col) == 9) {
                JProgressBar bar = new JProgressBar(0, 100);
                bar.setValue(Math.min(100, (Integer) value));
                bar.setStringPainted(true);
                bar.setString(value + "%");
                return bar;
            }
            JLabel l = new JLabel(String.valueOf(value), JLabel.CENTER);
            l.setOpaque(sel);
            l.setBackground(t.getSelectionBackground());
            return l;
        });
        JPanel north = new JPanel(new BorderLayout());
        north.add(UiUtil.title("Doktor Çalışma Saatleri ve Randevu Yoğunluğu"), BorderLayout.NORTH);
        north.add(UiUtil.row(new JLabel("Başlangıç:"), from, new JLabel("Bitiş:"), to, show,
                UiUtil.hint("Kapasite = çalışma süresi / randevu süresi; Doluluk = aktif randevu / kapasite")), BorderLayout.CENTER);
        add(north, BorderLayout.NORTH);
        add(UiUtil.scroll(table), BorderLayout.CENTER);
    }

    private String hoursText(DoctorWorkload w) {
        return ctx.workingHourRepo.findByDoctor(w.doctor().getId()).stream()
                .collect(Collectors.groupingBy(WorkingHour::getDayOfWeek, TreeMap::new,
                        Collectors.mapping(h -> h.getStartTime() + "-" + h.getEndTime(), Collectors.joining(","))))
                .entrySet().stream().map(e -> WorkingHour.shortDayLabel(e.getKey()) + " " + e.getValue())
                .collect(Collectors.joining(" | "));
    }

    @Override
    public void refresh() {
        model.setRows(ctx.appointments.workload(UiUtil.getDate(from), UiUtil.getDate(to)));
    }
}
