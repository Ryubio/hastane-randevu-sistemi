package com.hastane.ui.panels;

import com.hastane.AppContext;
import com.hastane.model.Branch;
import com.hastane.model.Polyclinic;
import com.hastane.ui.FormBuilder;
import com.hastane.ui.RefreshablePanel;
import com.hastane.ui.SimpleTableModel;
import com.hastane.ui.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridLayout;

/** Personel: branş (randevu süresiyle) ve poliklinik tanımları. */
public class BranchPanel extends RefreshablePanel {

    private final SimpleTableModel<Branch> branchModel = new SimpleTableModel<Branch>()
            .col("Branş", Branch::getName)
            .col("Randevu Süresi (dk)", b -> b.getSlotMinutes() == null ? "varsayılan" : b.getSlotMinutes());
    private final JTable branchTable = new JTable(branchModel);
    private final SimpleTableModel<Polyclinic> polyModel = new SimpleTableModel<Polyclinic>()
            .col("Poliklinik", Polyclinic::getName)
            .col("Branş", Polyclinic::getBranchName)
            .col("Konum", Polyclinic::getLocation);
    private final JTable polyTable = new JTable(polyModel);

    public BranchPanel(AppContext ctx) {
        super(ctx);
        JButton bAdd = UiUtil.button("Yeni Branş", UiUtil.SUCCESS);
        JButton bEdit = UiUtil.button("Düzenle", null);
        JButton bDel = UiUtil.button("Sil", UiUtil.DANGER);
        bAdd.addActionListener(e -> editBranch(null));
        bEdit.addActionListener(e -> {
            Branch b = UiUtil.selected(branchTable, branchModel);
            if (b != null) {
                editBranch(b);
            }
        });
        bDel.addActionListener(e -> {
            Branch b = UiUtil.selected(branchTable, branchModel);
            if (b != null && UiUtil.confirm(this, b.getName() + " branşı silinsin mi?")) {
                UiUtil.run(this, () -> {
                    ctx.branches.deleteBranch(b.getId());
                    refresh();
                });
            }
        });
        JButton pAdd = UiUtil.button("Yeni Poliklinik", UiUtil.SUCCESS);
        JButton pEdit = UiUtil.button("Düzenle", null);
        JButton pDel = UiUtil.button("Sil", UiUtil.DANGER);
        pAdd.addActionListener(e -> editPoly(null));
        pEdit.addActionListener(e -> {
            Polyclinic p = UiUtil.selected(polyTable, polyModel);
            if (p != null) {
                editPoly(p);
            }
        });
        pDel.addActionListener(e -> {
            Polyclinic p = UiUtil.selected(polyTable, polyModel);
            if (p != null && UiUtil.confirm(this, p.getName() + " silinsin mi?")) {
                UiUtil.run(this, () -> {
                    ctx.branches.deletePolyclinic(p.getId());
                    refresh();
                });
            }
        });

        JPanel left = new JPanel(new BorderLayout());
        left.setBorder(BorderFactory.createTitledBorder("Branşlar"));
        left.add(UiUtil.scroll(branchTable), BorderLayout.CENTER);
        left.add(UiUtil.row(bAdd, bEdit, bDel), BorderLayout.SOUTH);
        JPanel right = new JPanel(new BorderLayout());
        right.setBorder(BorderFactory.createTitledBorder("Poliklinikler"));
        right.add(UiUtil.scroll(polyTable), BorderLayout.CENTER);
        right.add(UiUtil.row(pAdd, pEdit, pDel), BorderLayout.SOUTH);
        JPanel grid = new JPanel(new GridLayout(1, 2, 10, 0));
        grid.add(left);
        grid.add(right);
        add(UiUtil.title("Branş ve Poliklinik Tanımları"), BorderLayout.NORTH);
        add(grid, BorderLayout.CENTER);
    }

    private void editBranch(Branch editing) {
        JTextField name = new JTextField(editing == null ? "" : editing.getName(), 20);
        JTextField minutes = new JTextField(editing == null || editing.getSlotMinutes() == null ? ""
                : editing.getSlotMinutes().toString(), 20);
        JPanel form = new FormBuilder().add("Branş adı:", name).add("Randevu süresi (dk, boş = varsayılan):", minutes).build();
        while (JOptionPane.showConfirmDialog(this, form, "Branş", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE)
                == JOptionPane.OK_OPTION) {
            if (UiUtil.run(this, () -> {
                Branch b = editing != null ? new Branch(editing.getId(), null, null) : new Branch();
                b.setName(name.getText());
                b.setSlotMinutes(UiUtil.parseOptionalInt(minutes.getText(), "Randevu süresi"));
                ctx.branches.saveBranch(b);
                refresh();
            })) {
                return;
            }
        }
    }

    private void editPoly(Polyclinic editing) {
        JTextField name = new JTextField(editing == null ? "" : editing.getName(), 20);
        JTextField location = new JTextField(editing == null ? "" : editing.getLocation(), 20);
        JComboBox<Branch> branch = new JComboBox<>();
        ctx.branches.listBranches().forEach(b -> {
            branch.addItem(b);
            if (editing != null && b.getId().equals(editing.getBranchId())) {
                branch.setSelectedItem(b);
            }
        });
        JPanel form = new FormBuilder().add("Poliklinik adı:", name).add("Branş:", branch).add("Konum:", location).build();
        while (JOptionPane.showConfirmDialog(this, form, "Poliklinik", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE)
                == JOptionPane.OK_OPTION) {
            if (UiUtil.run(this, () -> {
                Polyclinic p = new Polyclinic();
                p.setId(editing == null ? null : editing.getId());
                p.setName(name.getText());
                Branch b = (Branch) branch.getSelectedItem();
                p.setBranchId(b == null ? null : b.getId());
                p.setLocation(location.getText().trim());
                ctx.branches.savePolyclinic(p);
                refresh();
            })) {
                return;
            }
        }
    }

    @Override
    public boolean listensAppointmentEvents() {
        return false;
    }

    @Override
    public void refresh() {
        branchModel.setRows(ctx.branches.listBranches());
        polyModel.setRows(ctx.branches.listPolyclinics());
    }
}
