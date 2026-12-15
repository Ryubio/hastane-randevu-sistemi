package com.hastane.ui;

import com.hastane.AppContext;
import com.hastane.factory.UserFactory;
import com.hastane.model.Patient;
import com.hastane.model.Role;
import com.hastane.service.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Window;
import java.time.LocalDate;

/** Hasta kayıt/düzenleme formu (hastanın kendi kaydı veya personel tarafından). */
public class PatientFormDialog extends JDialog {

    public enum Mode { SELF_REGISTER, STAFF_CREATE, STAFF_EDIT }

    private final AppContext ctx;
    private final Mode mode;
    private final Patient editing;
    private Patient result;

    private final JTextField firstName = new JTextField(20);
    private final JTextField lastName = new JTextField(20);
    private final JTextField username = new JTextField(20);
    private final JTextField patientNo = new JTextField(20);
    private final JTextField email = new JTextField(20);
    private final JTextField phone = new JTextField(20);
    private final JSpinner birthDate = UiUtil.dateSpinner(LocalDate.of(1990, 1, 1));
    private final JComboBox<String> gender = new JComboBox<>(new String[]{"", "Kadın", "Erkek", "Belirtmek istemiyorum"});
    private final JTextField address = new JTextField(20);
    private final JPasswordField password = new JPasswordField(20);
    private final JPasswordField password2 = new JPasswordField(20);
    private final JCheckBox active = new JCheckBox("Aktif", true);

    public PatientFormDialog(Window owner, AppContext ctx, Patient editing, Mode mode) {
        super(owner, mode == Mode.STAFF_EDIT ? "Hasta Düzenle" : "Yeni Hasta Kaydı", ModalityType.APPLICATION_MODAL);
        this.ctx = ctx;
        this.mode = mode;
        this.editing = editing;

        FormBuilder f = new FormBuilder()
                .add("Ad *", firstName)
                .add("Soyad *", lastName)
                .add("Kullanıcı adı *", username);
        if (mode != Mode.SELF_REGISTER) {
            f.add("Hasta No (boşsa otomatik)", patientNo);
        }
        f.add("E-posta", email).add("Telefon *", phone).add("Doğum tarihi", birthDate)
                .add("Cinsiyet", gender).add("Adres", address);
        if (mode != Mode.STAFF_EDIT) {
            f.add("Şifre * (en az 6, harf+rakam)", password);
        }
        if (mode == Mode.SELF_REGISTER) {
            f.add("Şifre (tekrar) *", password2);
        }
        if (mode == Mode.STAFF_EDIT) {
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
        getRootPane().setDefaultButton(save);
        pack();
        setLocationRelativeTo(owner);
    }

    private void fill(Patient p) {
        firstName.setText(p.getFirstName());
        lastName.setText(p.getLastName());
        username.setText(p.getUsername());
        patientNo.setText(p.getPatientNo());
        email.setText(p.getEmail());
        phone.setText(p.getPhone());
        if (p.getBirthDate() != null) {
            UiUtil.setDate(birthDate, p.getBirthDate());
        }
        gender.setSelectedItem(p.getGender() == null ? "" : p.getGender());
        address.setText(p.getAddress());
        active.setSelected(p.isActive());
    }

    private void save() {
        UiUtil.run(this, () -> {
            Patient p = editing != null ? editing : (Patient) UserFactory.create(Role.PATIENT);
            p.setFirstName(firstName.getText());
            p.setLastName(lastName.getText());
            p.setUsername(username.getText());
            p.setPatientNo(patientNo.getText().isBlank() ? null : patientNo.getText().trim().toUpperCase(com.hastane.db.DatabaseManager.TR));
            p.setEmail(email.getText());
            p.setPhone(phone.getText());
            p.setBirthDate(UiUtil.getDate(birthDate));
            String g = (String) gender.getSelectedItem();
            p.setGender(g == null || g.isBlank() ? null : g);
            p.setAddress(address.getText());
            String pw = new String(password.getPassword());
            switch (mode) {
                case SELF_REGISTER -> result = ctx.patients.register(p, pw, new String(password2.getPassword()));
                case STAFF_CREATE -> result = ctx.patients.createByStaff(p, pw);
                case STAFF_EDIT -> {
                    p.setActive(active.isSelected());
                    result = ctx.patients.update(p);
                }
                default -> throw new ValidationException("Geçersiz form modu");
            }
            dispose();
        });
    }

    public Patient getResult() {
        return result;
    }
}
