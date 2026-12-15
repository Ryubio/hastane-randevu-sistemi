package com.hastane.ui.panels;

import com.hastane.AppContext;
import com.hastane.model.Appointment;
import com.hastane.model.AppointmentAction;
import com.hastane.model.AppointmentStatus;
import com.hastane.model.Doctor;
import com.hastane.ui.AppointmentActions;
import com.hastane.ui.RefreshablePanel;
import com.hastane.ui.SimpleTableModel;
import com.hastane.ui.UiUtil;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.time.LocalDate;
import java.util.Set;
import java.util.function.Consumer;

/** Personel: randevuları tarih aralığı, doktor, hasta ve duruma göre listeleme ve yönetme. */
public class StaffAppointmentsPanel extends RefreshablePanel {

    private final JSpinner from = UiUtil.dateSpinner(LocalDate.now().minusDays(7));
    private final JSpinner to = UiUtil.dateSpinner(LocalDate.now().plusDays(14));
    private final JComboBox<Object> doctor = new JComboBox<>();
    private final JTextField patient = new JTextField(12);
    private final JComboBox<Object> status = new JComboBox<>();
    private final JLabel countLabel = new JLabel();
    private final SimpleTableModel<Appointment> model = new SimpleTableModel<Appointment>()
            .col("No", Appointment::getId)
            .col("Tarih", a -> UiUtil.format(a.getDate()))
            .col("Saat", a -> a.getStartTime() + " - " + a.getEndTime())
            .col("Doktor", Appointment::getDoctorName)
            .col("Branş", Appointment::getBranchName)
            .col("Hasta", Appointment::getPatientName)
            .col("Hasta No", Appointment::getPatientNo)
            .col("Durum", a -> a.getStatus().getLabel());
    private final JTable table = new JTable(model);
    private final JButton arrived = UiUtil.button("Geldi", UiUtil.SUCCESS);
    private final JButton noShow = UiUtil.button("Gelmedi", UiUtil.DANGER);
    private final JButton reschedule = UiUtil.button("Saati Güncelle", UiUtil.PRIMARY);
    private final JButton cancel = UiUtil.button("İptal Et", UiUtil.DANGER);
    private boolean loading;

    public StaffAppointmentsPanel(AppContext ctx) {
        super(ctx);
        status.addItem("Tümü");
        for (AppointmentStatus s : AppointmentStatus.values()) {
            status.addItem(s);
        }
        JButton filter = UiUtil.button("Listele", UiUtil.PRIMARY);
        filter.addActionListener(e -> UiUtil.run(this, this::load));
        patient.addActionListener(e -> UiUtil.run(this, this::load));
        JButton detail = UiUtil.button("Detay", null);
        detail.addActionListener(e -> act(a -> AppointmentActions.showDetail(this, ctx, a)));
        arrived.addActionListener(e -> act(a -> AppointmentActions.markArrived(this, ctx, a)));
        noShow.addActionListener(e -> act(a -> AppointmentActions.markNoShow(this, ctx, a)));
        reschedule.addActionListener(e -> act(a -> AppointmentActions.reschedule(this, ctx, a)));
        cancel.addActionListener(e -> act(a -> AppointmentActions.cancel(this, ctx, a)));
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());

        JPanel north = new JPanel(new BorderLayout());
        north.add(UiUtil.title("Randevular"), BorderLayout.NORTH);
        north.add(UiUtil.row(new JLabel("Başlangıç:"), from, new JLabel("Bitiş:"), to, new JLabel("Doktor:"), doctor,
                new JLabel("Hasta (ad/no):"), patient, new JLabel("Durum:"), status, filter), BorderLayout.CENTER);
        add(north, BorderLayout.NORTH);
        add(UiUtil.scroll(table), BorderLayout.CENTER);
        add(UiUtil.row(detail, arrived, noShow, reschedule, cancel, countLabel), BorderLayout.SOUTH);
        updateButtons();
    }

    private void act(Consumer<Appointment> c) {
        Appointment a = UiUtil.selected(table, model);
        if (a == null) {
            UiUtil.warn(this, "Lütfen bir randevu seçiniz.");
            return;
        }
        c.accept(a);
        UiUtil.run(this, this::load);
    }

    private void updateButtons() {
        Appointment a = UiUtil.selected(table, model);
        Set<AppointmentAction> allowed = a == null ? Set.of() : ctx.appointments.allowedActions(a);
        arrived.setEnabled(allowed.contains(AppointmentAction.MARK_ARRIVED));
        noShow.setEnabled(allowed.contains(AppointmentAction.MARK_NO_SHOW));
        reschedule.setEnabled(allowed.contains(AppointmentAction.RESCHEDULE));
        cancel.setEnabled(allowed.contains(AppointmentAction.CANCEL));
    }

    @Override
    public void refresh() {
        loading = true;
        Object sel = doctor.getSelectedItem();
        doctor.removeAllItems();
        doctor.addItem("Tümü");
        for (Doctor d : ctx.doctors.search("", null)) {
            doctor.addItem(d);
            if (sel instanceof Doctor s && s.getId().equals(d.getId())) {
                doctor.setSelectedItem(d);
            }
        }
        loading = false;
        load();
    }

    private void load() {
        if (loading) {
            return;
        }
        Integer doctorId = doctor.getSelectedItem() instanceof Doctor d ? d.getId() : null;
        AppointmentStatus st = status.getSelectedItem() instanceof AppointmentStatus s ? s : null;
        model.setRows(ctx.appointments.search(UiUtil.getDate(from), UiUtil.getDate(to), doctorId, patient.getText(), st));
        countLabel.setText("   Toplam: " + model.getRowCount() + " randevu");
        updateButtons();
    }
}
