package com.hastane.ui.panels;

import com.hastane.AppContext;
import com.hastane.model.Appointment;
import com.hastane.model.AppointmentAction;
import com.hastane.model.WorkingHour;
import com.hastane.ui.AppointmentActions;
import com.hastane.ui.RefreshablePanel;
import com.hastane.ui.SimpleTableModel;
import com.hastane.ui.UiUtil;

import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JSpinner;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** Doktor: günlük/haftalık randevu takvimi ve durum güncelleme (Geldi, Gelmedi, Tamamla, Not, İptal). */
public class DoctorCalendarPanel extends RefreshablePanel {

    private final int doctorId;
    private final JSpinner date = UiUtil.dateSpinner(LocalDate.now());
    private final JRadioButton daily = new JRadioButton("Günlük", true);
    private final JRadioButton weekly = new JRadioButton("Haftalık");
    private final JLabel rangeLabel = new JLabel();
    private final SimpleTableModel<Appointment> model = new SimpleTableModel<Appointment>()
            .col("No", Appointment::getId)
            .col("Gün", a -> WorkingHour.dayLabel(a.getDate().getDayOfWeek()))
            .col("Tarih", a -> UiUtil.format(a.getDate()))
            .col("Saat", a -> a.getStartTime() + " - " + a.getEndTime())
            .col("Hasta", Appointment::getPatientName)
            .col("Hasta No", Appointment::getPatientNo)
            .col("Telefon", Appointment::getPatientPhone)
            .col("Durum", a -> a.getStatus().getLabel())
            .col("Muayene Notu", Appointment::getNote);
    private final JTable table = new JTable(model);
    private final JButton arrived = UiUtil.button("Geldi", UiUtil.SUCCESS);
    private final JButton noShow = UiUtil.button("Gelmedi", UiUtil.DANGER);
    private final JButton complete = UiUtil.button("Muayeneyi Tamamla", UiUtil.PRIMARY);
    private final JButton note = UiUtil.button("Not Ekle/Düzenle", null);
    private final JButton cancel = UiUtil.button("İptal Et", UiUtil.DANGER);
    private final JButton detail = UiUtil.button("Detay / Hasta Bilgisi", null);

    public DoctorCalendarPanel(AppContext ctx, int doctorId) {
        super(ctx);
        this.doctorId = doctorId;
        ButtonGroup g = new ButtonGroup();
        g.add(daily);
        g.add(weekly);
        daily.addActionListener(e -> UiUtil.run(this, this::refresh));
        weekly.addActionListener(e -> UiUtil.run(this, this::refresh));
        date.addChangeListener(e -> UiUtil.run(this, this::refresh));
        JButton prev = UiUtil.button("◀", null);
        JButton next = UiUtil.button("▶", null);
        JButton today = UiUtil.button("Bugün", null);
        prev.addActionListener(e -> shift(-1));
        next.addActionListener(e -> shift(1));
        today.addActionListener(e -> UiUtil.setDate(date, LocalDate.now()));

        detail.addActionListener(e -> act(a -> AppointmentActions.showDetail(this, ctx, a)));
        arrived.addActionListener(e -> act(a -> AppointmentActions.markArrived(this, ctx, a)));
        noShow.addActionListener(e -> act(a -> AppointmentActions.markNoShow(this, ctx, a)));
        complete.addActionListener(e -> act(a -> AppointmentActions.complete(this, ctx, a)));
        note.addActionListener(e -> act(a -> AppointmentActions.editNote(this, ctx, a)));
        cancel.addActionListener(e -> act(a -> AppointmentActions.cancel(this, ctx, a)));
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());

        JPanel north = new JPanel(new BorderLayout());
        north.add(UiUtil.title("Randevu Takvimim"), BorderLayout.NORTH);
        north.add(UiUtil.row(daily, weekly, prev, date, next, today, rangeLabel), BorderLayout.CENTER);
        add(north, BorderLayout.NORTH);
        add(UiUtil.scroll(table), BorderLayout.CENTER);
        add(UiUtil.row(detail, arrived, noShow, complete, note, cancel), BorderLayout.SOUTH);
        updateButtons();
    }

    private void shift(int dir) {
        LocalDate d = UiUtil.getDate(date);
        UiUtil.setDate(date, weekly.isSelected() ? d.plusWeeks(dir) : d.plusDays(dir));
    }

    private void act(Consumer<Appointment> c) {
        Appointment a = UiUtil.selected(table, model);
        if (a == null) {
            UiUtil.warn(this, "Lütfen bir randevu seçiniz.");
            return;
        }
        c.accept(a);
        UiUtil.run(this, this::refresh);
    }

    /** Butonlar, seçili randevunun durumunun (State) izin verdiği işlemlere göre aktifleşir. */
    private void updateButtons() {
        Appointment a = UiUtil.selected(table, model);
        Set<AppointmentAction> allowed = a == null ? Set.of() : ctx.appointments.allowedActions(a);
        detail.setEnabled(a != null);
        arrived.setEnabled(allowed.contains(AppointmentAction.MARK_ARRIVED));
        noShow.setEnabled(allowed.contains(AppointmentAction.MARK_NO_SHOW));
        complete.setEnabled(allowed.contains(AppointmentAction.COMPLETE));
        cancel.setEnabled(allowed.contains(AppointmentAction.CANCEL));
        note.setEnabled(a != null && a.getStatus() != com.hastane.model.AppointmentStatus.CANCELLED);
    }

    @Override
    public void refresh() {
        LocalDate d = UiUtil.getDate(date);
        LocalDate from = weekly.isSelected() ? d.with(DayOfWeek.MONDAY) : d;
        LocalDate to = weekly.isSelected() ? from.plusDays(6) : d;
        List<Appointment> list = ctx.appointments.listForDoctor(doctorId, from, to);
        model.setRows(list);
        long active = list.stream().filter(Appointment::occupiesSlot).count();
        rangeLabel.setText(" " + (from.equals(to) ? UiUtil.format(from) : UiUtil.format(from) + " - " + UiUtil.format(to))
                + "  |  " + list.size() + " randevu (" + active + " aktif/sonuçlanan)");
        updateButtons();
    }
}
