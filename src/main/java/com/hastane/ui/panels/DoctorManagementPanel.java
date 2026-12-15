package com.hastane.ui.panels;

import com.hastane.AppContext;
import com.hastane.model.Branch;
import com.hastane.model.Doctor;
import com.hastane.ui.DoctorFormDialog;
import com.hastane.ui.RefreshablePanel;
import com.hastane.ui.SimpleTableModel;
import com.hastane.ui.UiUtil;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;

/** Personel: doktor kayıtları CRUD ve arama (ad, soyad, branş). */
public class DoctorManagementPanel extends RefreshablePanel {

    private final JTextField search = new JTextField(16);
    private final JComboBox<Object> branch = new JComboBox<>();
    private final SimpleTableModel<Doctor> model = new SimpleTableModel<Doctor>()
            .col("Unvan", Doctor::getTitle)
            .col("Ad", Doctor::getFirstName)
            .col("Soyad", Doctor::getLastName)
            .col("Kullanıcı adı", Doctor::getUsername)
            .col("Branş", Doctor::getBranchName)
            .col("Poliklinik", Doctor::getPolyclinicName)
            .col("Süre (dk)", d -> d.getSlotMinutes() == null ? "branş" : d.getSlotMinutes())
            .col("Telefon", Doctor::getPhone)
            .col("Durum", d -> d.isActive() ? "Aktif" : "Pasif");
    private final JTable table = new JTable(model);

    public DoctorManagementPanel(AppContext ctx) {
        super(ctx);
        JButton find = UiUtil.button("Ara", UiUtil.PRIMARY);
        find.addActionListener(e -> UiUtil.run(this, this::search));
        search.addActionListener(e -> UiUtil.run(this, this::search));
        JButton add = UiUtil.button("Yeni Doktor", UiUtil.SUCCESS);
        JButton edit = UiUtil.button("Düzenle", null);
        JButton del = UiUtil.button("Sil", UiUtil.DANGER);
        JButton toggle = UiUtil.button("Aktif/Pasif", null);
        add.addActionListener(e -> {
            DoctorFormDialog d = new DoctorFormDialog(SwingUtilities.getWindowAncestor(this), ctx, null);
            d.setVisible(true);
            UiUtil.run(this, this::search);
        });
        edit.addActionListener(e -> withSelected(doc -> new DoctorFormDialog(SwingUtilities.getWindowAncestor(this), ctx,
                ctx.doctors.getById(doc.getId())).setVisible(true)));
        del.addActionListener(e -> withSelected(doc -> {
            if (UiUtil.confirm(this, doc.getDisplayName() + " kaydı kalıcı olarak silinsin mi?")) {
                ctx.doctors.delete(doc.getId());
            }
        }));
        toggle.addActionListener(e -> withSelected(doc -> ctx.doctors.setActive(doc.getId(), !doc.isActive())));

        JPanel north = new JPanel(new BorderLayout());
        north.add(UiUtil.title("Doktor Kayıtları"), BorderLayout.NORTH);
        north.add(UiUtil.row(new JLabel("Ad / Soyad:"), search, new JLabel("Branş:"), branch, find), BorderLayout.CENTER);
        add(north, BorderLayout.NORTH);
        add(UiUtil.scroll(table), BorderLayout.CENTER);
        add(UiUtil.row(add, edit, del, toggle), BorderLayout.SOUTH);
    }

    private void withSelected(java.util.function.Consumer<Doctor> c) {
        Doctor d = UiUtil.selected(table, model);
        if (d == null) {
            UiUtil.warn(this, "Lütfen bir doktor seçiniz.");
            return;
        }
        UiUtil.run(this, () -> {
            c.accept(d);
            search();
        });
    }

    @Override
    public boolean listensAppointmentEvents() {
        return false;
    }

    @Override
    public void refresh() {
        Object sel = branch.getSelectedItem();
        branch.removeAllItems();
        branch.addItem("Tümü");
        ctx.branches.listBranches().forEach(branch::addItem);
        if (sel != null) {
            branch.setSelectedItem(sel);
        }
        search();
    }

    private void search() {
        Integer b = branch.getSelectedItem() instanceof Branch br ? br.getId() : null;
        model.setRows(ctx.doctors.search(search.getText(), b));
    }
}
