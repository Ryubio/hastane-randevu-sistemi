package com.hastane.ui;

import com.hastane.AppContext;
import com.hastane.factory.UserFactory;
import com.hastane.model.Branch;
import com.hastane.model.Doctor;
import com.hastane.model.Polyclinic;
import com.hastane.model.Role;
import com.hastane.service.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Window;

/** Personelin doktor kaydı oluşturma/düzenleme formu. */
public class DoctorFormDialog extends JDialog {

    private final AppContext ctx;
    private final Doctor editing;
    private Doctor result;

    private final JTextField title = new JTextField("Uzm. Dr.", 20);
    private final JTextField firstName = new JTextField(20);
    private final JTextField lastName = new JTextField(20);
    private final JTextField username = new JTextField(20);
    private final JTextField email = new JTextField(20);
    private final JTextField phone = new JTextField(20);
    private final JComboBox<Branch> branch = new JComboBox<>();
    private final JComboBox<Polyclinic> polyclinic = new JComboBox<>();
    private final JTextField slotMinutes = new JTextField(20);
    private final JPasswordField password = new JPasswordField(20);
    private final JCheckBox active = new JCheckBox("Aktif", true);

    public DoctorFormDialog(Window owner, AppContext ctx, Doctor editing) {
        super(owner, editing == null ? "Yeni Doktor" : "Doktor Düzenle", ModalityType.APPLICATION_MODAL);
        this.ctx = ctx;
        this.editing = editing;

        ctx.branches.listBranches().forEach(branch::addItem);
        branch.addActionListener(e -> loadPolyclinics());
        loadPolyclinics();

        FormBuilder f = new FormBuilder()
                .add("Unvan", title).add("Ad *", firstName).add("Soyad *", lastName)
                .add("Kullanıcı adı *", username).add("E-posta *", email).add("Telefon *", phone)
                .add("Branş *", branch).add("Poliklinik", polyclinic)
                .add("Randevu süresi (dk, boş = branş)", slotMinutes);
        if (editing == null) {
            f.add("Şifre *", password);
        } else {
            f.add("Durum", active);
            fill(editing);
        }

        JButton save = UiUtil.button("Kaydet", UiUtil.PRIMARY);
        JButton cancel = UiUtil.button("Vazgeç", null);
        save.addActionListener(e -> save());
        cancel.addActionListener(e -> dispose());

        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        root.add(f.build(), BorderLayout.CENTER);
        root.add(UiUtil.row(save, cancel), BorderLayout.SOUTH);
        setContentPane(root);
        pack();
        setLocationRelativeTo(owner);
    }

    private void loadPolyclinics() {
        polyclinic.removeAllItems();
        polyclinic.addItem(null);
        Branch b = (Branch) branch.getSelectedItem();
        if (b != null) {
            ctx.branches.listPolyclinics(b.getId()).forEach(polyclinic::addItem);
        }
    }

    private void fill(Doctor d) {
        title.setText(d.getTitle());
        firstName.setText(d.getFirstName());
        lastName.setText(d.getLastName());
        username.setText(d.getUsername());
        email.setText(d.getEmail());
        phone.setText(d.getPhone());
        for (int i = 0; i < branch.getItemCount(); i++) {
            if (branch.getItemAt(i).getId().equals(d.getBranchId())) {
                branch.setSelectedIndex(i);
            }
        }
        loadPolyclinics();
        for (int i = 0; i < polyclinic.getItemCount(); i++) {
            Polyclinic p = polyclinic.getItemAt(i);
            if (p != null && p.getId().equals(d.getPolyclinicId())) {
                polyclinic.setSelectedIndex(i);
            }
        }
        slotMinutes.setText(d.getSlotMinutes() == null ? "" : d.getSlotMinutes().toString());
        active.setSelected(d.isActive());
    }

    private void save() {
        UiUtil.run(this, () -> {
            Doctor d = editing != null ? editing : (Doctor) UserFactory.create(Role.DOCTOR);
            Branch b = (Branch) branch.getSelectedItem();
            if (b == null) {
                throw new ValidationException("Önce Branşlar sekmesinden bir branş tanımlayınız.");
            }
            Polyclinic p = (Polyclinic) polyclinic.getSelectedItem();
            d.setTitle(title.getText().trim());
            d.setFirstName(firstName.getText());
            d.setLastName(lastName.getText());
            d.setUsername(username.getText());
            d.setEmail(email.getText());
            d.setPhone(phone.getText());
            d.setBranchId(b.getId());
            d.setPolyclinicId(p == null ? null : p.getId());
            d.setSlotMinutes(UiUtil.parseOptionalInt(slotMinutes.getText(), "Randevu süresi"));
            if (editing == null) {
                result = ctx.doctors.create(d, new String(password.getPassword()));
            } else {
                d.setActive(active.isSelected());
                result = ctx.doctors.update(d);
            }
            dispose();
        });
    }

    public Doctor getResult() {
        return result;
    }
}
