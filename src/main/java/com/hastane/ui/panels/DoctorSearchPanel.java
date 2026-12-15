package com.hastane.ui.panels;

import com.hastane.AppContext;
import com.hastane.model.Branch;
import com.hastane.model.Doctor;
import com.hastane.ui.RefreshablePanel;
import com.hastane.ui.SimpleTableModel;
import com.hastane.ui.UiUtil;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.util.function.Consumer;

/** Hasta: doktorları ad, soyad veya branşa göre arama. */
public class DoctorSearchPanel extends RefreshablePanel {

    private final JTextField text = new JTextField(16);
    private final JComboBox<Object> branch = new JComboBox<>();
    private final SimpleTableModel<Doctor> model = new SimpleTableModel<Doctor>()
            .col("Doktor", Doctor::getDisplayName)
            .col("Branş", Doctor::getBranchName)
            .col("Poliklinik", Doctor::getPolyclinicName)
            .col("E-posta", Doctor::getEmail);
    private final JTable table = new JTable(model);

    public DoctorSearchPanel(AppContext ctx, Consumer<Doctor> onBook) {
        super(ctx);
        JButton search = UiUtil.button("Ara", UiUtil.PRIMARY);
        search.addActionListener(e -> UiUtil.run(this, this::search));
        text.addActionListener(e -> UiUtil.run(this, this::search));
        JButton book = UiUtil.button("Seçili Doktordan Randevu Al", UiUtil.SUCCESS);
        book.addActionListener(e -> {
            Doctor d = UiUtil.selected(table, model);
            if (d == null) {
                UiUtil.warn(this, "Lütfen bir doktor seçiniz.");
            } else {
                onBook.accept(d);
            }
        });
        JPanel north = new JPanel(new BorderLayout());
        north.add(UiUtil.title("Doktor Ara"), BorderLayout.NORTH);
        north.add(UiUtil.row(new JLabel("Ad / Soyad:"), text, new JLabel("Branş:"), branch, search), BorderLayout.CENTER);
        add(north, BorderLayout.NORTH);
        add(UiUtil.scroll(table), BorderLayout.CENTER);
        add(UiUtil.row(book), BorderLayout.SOUTH);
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
        model.setRows(ctx.doctors.search(text.getText(), b));
    }
}
