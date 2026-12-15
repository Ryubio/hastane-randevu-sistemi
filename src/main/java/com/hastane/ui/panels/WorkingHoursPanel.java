package com.hastane.ui.panels;

import com.hastane.AppContext;
import com.hastane.model.Doctor;
import com.hastane.model.WorkingHour;
import com.hastane.service.ValidationException;
import com.hastane.ui.FormBuilder;
import com.hastane.ui.RefreshablePanel;
import com.hastane.ui.SimpleTableModel;
import com.hastane.ui.UiUtil;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.time.DayOfWeek;
import java.time.LocalTime;

/**
 * Çalışma günleri ve saat aralıkları. Doktor modunda yalnızca kendi takvimi (fixedDoctorId),
 * personel modunda doktor seçilerek herkesin takvimi yönetilir.
 */
public class WorkingHoursPanel extends RefreshablePanel {

    private final Integer fixedDoctorId;
    private final JComboBox<Doctor> doctorCombo = new JComboBox<>();
    private final JLabel info = new JLabel();
    private final SimpleTableModel<WorkingHour> model = new SimpleTableModel<WorkingHour>()
            .col("Gün", w -> WorkingHour.dayLabel(w.getDayOfWeek()))
            .col("Başlangıç", WorkingHour::getStartTime)
            .col("Bitiş", WorkingHour::getEndTime)
            .col("Süre (dk)", WorkingHour::durationMinutes);
    private final JTable table = new JTable(model);
    private boolean loading;

    public WorkingHoursPanel(AppContext ctx, Integer fixedDoctorId) {
        super(ctx);
        this.fixedDoctorId = fixedDoctorId;
        JButton add = UiUtil.button("Aralık Ekle", UiUtil.PRIMARY);
        JButton edit = UiUtil.button("Düzenle", null);
        JButton del = UiUtil.button("Sil", UiUtil.DANGER);
        add.addActionListener(e -> openForm(null));
        edit.addActionListener(e -> {
            WorkingHour w = UiUtil.selected(table, model);
            if (w == null) {
                UiUtil.warn(this, "Lütfen bir aralık seçiniz.");
            } else {
                openForm(w);
            }
        });
        del.addActionListener(e -> {
            WorkingHour w = UiUtil.selected(table, model);
            if (w != null && UiUtil.confirm(this, "Seçili çalışma aralığı silinsin mi?")) {
                UiUtil.run(this, () -> {
                    ctx.schedule.deleteWorkingHour(w);
                    refresh();
                });
            }
        });
        doctorCombo.addActionListener(e -> {
            if (!loading) {
                UiUtil.run(this, this::loadHours);
            }
        });

        JPanel north = new JPanel(new BorderLayout());
        north.add(UiUtil.title(fixedDoctorId != null ? "Branş, Poliklinik ve Çalışma Saatlerim" : "Doktor Çalışma Takvimleri"),
                BorderLayout.NORTH);
        if (fixedDoctorId == null) {
            north.add(UiUtil.row(new JLabel("Doktor:"), doctorCombo), BorderLayout.CENTER);
        }
        north.add(info, BorderLayout.SOUTH);
        add(north, BorderLayout.NORTH);
        add(UiUtil.scroll(table), BorderLayout.CENTER);
        add(UiUtil.row(add, edit, del, UiUtil.hint("Planlı randevuları dışarıda bırakan değişikliklere izin verilmez.")),
                BorderLayout.SOUTH);
    }

    @Override
    public boolean listensAppointmentEvents() {
        return false;
    }

    @Override
    public void refresh() {
        if (fixedDoctorId == null) {
            loading = true;
            Doctor sel = (Doctor) doctorCombo.getSelectedItem();
            doctorCombo.removeAllItems();
            for (Doctor d : ctx.doctors.search("", null)) {
                doctorCombo.addItem(d);
                if (sel != null && sel.getId().equals(d.getId())) {
                    doctorCombo.setSelectedItem(d);
                }
            }
            loading = false;
        }
        loadHours();
    }

    private Integer currentDoctorId() {
        if (fixedDoctorId != null) {
            return fixedDoctorId;
        }
        Doctor d = (Doctor) doctorCombo.getSelectedItem();
        return d == null ? null : d.getId();
    }

    private void loadHours() {
        Integer id = currentDoctorId();
        if (id == null) {
            model.setRows(java.util.List.of());
            info.setText(" ");
            return;
        }
        Doctor d = ctx.doctors.getById(id);
        info.setText("<html>" + d.getDisplayName() + " — " + d.getProfileSummary() + " — Randevu süresi: "
                + ctx.schedule.slotMinutes(d) + " dk — Haftalık çalışma: "
                + String.format("%.1f", ctx.schedule.weeklyHours(id)) + " saat</html>");
        model.setRows(ctx.schedule.listWorkingHours(id));
    }

    private void openForm(WorkingHour editing) {
        Integer doctorId = currentDoctorId();
        if (doctorId == null) {
            UiUtil.warn(this, "Önce doktor seçiniz.");
            return;
        }
        JComboBox<DayOfWeek> day = new JComboBox<>(DayOfWeek.values());
        day.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index,
                                                                   boolean sel, boolean focus) {
                Object label = value instanceof DayOfWeek d ? WorkingHour.dayLabel(d) : value;
                return super.getListCellRendererComponent(list, label, index, sel, focus);
            }
        });
        JComboBox<LocalTime> start = UiUtil.timeCombo(LocalTime.of(9, 0));
        JComboBox<LocalTime> end = UiUtil.timeCombo(LocalTime.of(17, 0));
        if (editing != null) {
            day.setSelectedItem(editing.getDayOfWeek());
            start.setSelectedItem(editing.getStartTime());
            end.setSelectedItem(editing.getEndTime());
        }
        JPanel form = new FormBuilder().add("Gün:", day).add("Başlangıç:", start).add("Bitiş:", end).build();
        while (JOptionPane.showConfirmDialog(this, form, editing == null ? "Çalışma Aralığı Ekle" : "Çalışma Aralığı Düzenle",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            boolean ok = UiUtil.run(this, () -> {
                WorkingHour w = editing != null ? copy(editing) : new WorkingHour();
                w.setDoctorId(doctorId);
                w.setDayOfWeek((DayOfWeek) day.getSelectedItem());
                w.setStartTime((LocalTime) start.getSelectedItem());
                w.setEndTime((LocalTime) end.getSelectedItem());
                if (w.getDayOfWeek() == null) {
                    throw new ValidationException("Gün seçiniz.");
                }
                ctx.schedule.saveWorkingHour(w);
            });
            if (ok) {
                UiUtil.run(this, this::loadHours);
                return;
            }
        }
    }

    private static WorkingHour copy(WorkingHour w) {
        return new WorkingHour(w.getId(), w.getDoctorId(), w.getDayOfWeek(), w.getStartTime(), w.getEndTime());
    }
}
