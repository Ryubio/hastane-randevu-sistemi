package com.hastane.ui.panels;

import com.hastane.AppContext;
import com.hastane.model.Appointment;
import com.hastane.model.Patient;
import com.hastane.ui.PatientFormDialog;
import com.hastane.ui.RefreshablePanel;
import com.hastane.ui.SimpleTableModel;
import com.hastane.ui.UiUtil;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;

/** Personel: hasta kayıtları CRUD ve arama (ad, soyad, hasta no). */
public class PatientManagementPanel extends RefreshablePanel {

    private final JTextField search = new JTextField(18);
    private final SimpleTableModel<Patient> model = new SimpleTableModel<Patient>()
            .col("Hasta No", Patient::getPatientNo)
            .col("Ad", Patient::getFirstName)
            .col("Soyad", Patient::getLastName)
            .col("Kullanıcı adı", Patient::getUsername)
            .col("Telefon", Patient::getPhone)
            .col("E-posta", Patient::getEmail)
            .col("Doğum Tarihi", p -> UiUtil.format(p.getBirthDate()))
            .col("Durum", p -> p.isActive() ? "Aktif" : "Pasif");
    private final JTable table = new JTable(model);

    public PatientManagementPanel(AppContext ctx) {
        super(ctx);
        JButton find = UiUtil.button("Ara", UiUtil.PRIMARY);
        find.addActionListener(e -> UiUtil.run(this, this::refresh));
        search.addActionListener(e -> UiUtil.run(this, this::refresh));
        JButton add = UiUtil.button("Yeni Hasta", UiUtil.SUCCESS);
        JButton edit = UiUtil.button("Düzenle", null);
        JButton del = UiUtil.button("Sil", UiUtil.DANGER);
        JButton toggle = UiUtil.button("Aktif/Pasif", null);
        JButton appts = UiUtil.button("Randevu Geçmişi", null);
        add.addActionListener(e -> {
            PatientFormDialog d = new PatientFormDialog(SwingUtilities.getWindowAncestor(this), ctx, null,
                    PatientFormDialog.Mode.STAFF_CREATE);
            d.setVisible(true);
            if (d.getResult() != null) {
                UiUtil.info(this, "Hasta kaydedildi. Hasta No: " + d.getResult().getPatientNo());
                UiUtil.run(this, this::refresh);
            }
        });
        edit.addActionListener(e -> withSelected(p -> {
            PatientFormDialog d = new PatientFormDialog(SwingUtilities.getWindowAncestor(this), ctx,
                    ctx.patients.getById(p.getId()), PatientFormDialog.Mode.STAFF_EDIT);
            d.setVisible(true);
        }));
        del.addActionListener(e -> withSelected(p -> {
            if (UiUtil.confirm(this, p.getFullName() + " kaydı kalıcı olarak silinsin mi?")) {
                ctx.patients.delete(p.getId());
            }
        }));
        toggle.addActionListener(e -> withSelected(p -> ctx.patients.setActive(p.getId(), !p.isActive())));
        appts.addActionListener(e -> withSelected(this::showAppointments));

        JPanel north = new JPanel(new BorderLayout());
        north.add(UiUtil.title("Hasta Kayıtları"), BorderLayout.NORTH);
        north.add(UiUtil.row(new JLabel("Ad / Soyad / Hasta No:"), search, find), BorderLayout.CENTER);
        add(north, BorderLayout.NORTH);
        add(UiUtil.scroll(table), BorderLayout.CENTER);
        add(UiUtil.row(add, edit, del, toggle, appts), BorderLayout.SOUTH);
    }

    private void withSelected(java.util.function.Consumer<Patient> c) {
        Patient p = UiUtil.selected(table, model);
        if (p == null) {
            UiUtil.warn(this, "Lütfen bir hasta seçiniz.");
            return;
        }
        UiUtil.run(this, () -> {
            c.accept(p);
            refresh();
        });
    }

    private void showAppointments(Patient p) {
        SimpleTableModel<Appointment> m = new SimpleTableModel<Appointment>()
                .col("No", Appointment::getId).col("Tarih", a -> UiUtil.format(a.getDate()))
                .col("Saat", Appointment::getStartTime).col("Doktor", Appointment::getDoctorName)
                .col("Branş", Appointment::getBranchName).col("Durum", a -> a.getStatus().getLabel());
        m.setRows(ctx.appointments.listForPatient(p.getId()));
        JScrollPane sp = UiUtil.scroll(new JTable(m));
        sp.setPreferredSize(new Dimension(640, 300));
        JOptionPane.showMessageDialog(this, sp, p.getFullName() + " - Randevu Geçmişi", JOptionPane.PLAIN_MESSAGE);
    }

    @Override
    public boolean listensAppointmentEvents() {
        return false;
    }

    @Override
    public void refresh() {
        model.setRows(ctx.patients.search(search.getText()));
    }
}
