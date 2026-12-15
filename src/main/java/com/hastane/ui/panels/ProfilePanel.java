package com.hastane.ui.panels;

import com.hastane.AppContext;
import com.hastane.model.Patient;
import com.hastane.model.User;
import com.hastane.service.SessionManager;
import com.hastane.ui.FormBuilder;
import com.hastane.ui.RefreshablePanel;
import com.hastane.ui.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridLayout;

/** Tüm roller: kendi profilini görüntüleme, iletişim bilgisi güncelleme ve şifre değiştirme. */
public class ProfilePanel extends RefreshablePanel {

    private final JLabel name = new JLabel();
    private final JLabel username = new JLabel();
    private final JLabel role = new JLabel();
    private final JLabel summary = new JLabel();
    private final JLabel birth = new JLabel();
    private final JTextField email = new JTextField(24);
    private final JTextField phone = new JTextField(24);
    private final JTextField address = new JTextField(24);
    private final JPasswordField oldPw = new JPasswordField(24);
    private final JPasswordField newPw = new JPasswordField(24);
    private final JPasswordField newPw2 = new JPasswordField(24);

    public ProfilePanel(AppContext ctx) {
        super(ctx);
        boolean patient = SessionManager.getInstance().getCurrentUser() instanceof Patient;
        FormBuilder info = new FormBuilder().add("Ad Soyad:", name).add("Kullanıcı adı:", username)
                .add("Rol:", role).add("Bilgi:", summary);
        if (patient) {
            info.add("Doğum tarihi:", birth);
        }
        info.add("E-posta:", email).add("Telefon:", phone);
        if (patient) {
            info.add("Adres:", address);
        }
        JButton save = UiUtil.button("İletişim Bilgilerini Kaydet", UiUtil.PRIMARY);
        save.addActionListener(e -> saveContact(patient));
        JPanel left = new JPanel(new BorderLayout());
        left.setBorder(BorderFactory.createTitledBorder("Profil Bilgilerim"));
        left.add(info.build(), BorderLayout.NORTH);
        left.add(UiUtil.row(save), BorderLayout.CENTER);

        JButton change = UiUtil.button("Şifreyi Değiştir", UiUtil.PRIMARY);
        change.addActionListener(e -> changePassword());
        JPanel right = new JPanel(new BorderLayout());
        right.setBorder(BorderFactory.createTitledBorder("Şifre Değiştir"));
        right.add(new FormBuilder().add("Mevcut şifre:", oldPw).add("Yeni şifre:", newPw)
                .add("Yeni şifre (tekrar):", newPw2).build(), BorderLayout.NORTH);
        right.add(UiUtil.row(change), BorderLayout.CENTER);

        JPanel grid = new JPanel(new GridLayout(1, 2, 12, 0));
        grid.add(left);
        grid.add(right);
        add(grid, BorderLayout.NORTH);
    }

    @Override
    public boolean listensAppointmentEvents() {
        return false;
    }

    @Override
    public void refresh() {
        User u = SessionManager.getInstance().requireLoggedIn();
        name.setText(u.getFullName());
        username.setText(u.getUsername());
        role.setText(u.getRole().getLabel());
        summary.setText(u.getProfileSummary());
        email.setText(u.getEmail());
        phone.setText(u.getPhone());
        if (u instanceof Patient p) {
            address.setText(p.getAddress());
            birth.setText(UiUtil.format(p.getBirthDate()));
        }
    }

    private void saveContact(boolean patient) {
        if (UiUtil.run(this, () -> {
            if (patient) {
                ctx.patients.updateOwnProfile(email.getText(), phone.getText(), address.getText());
            } else {
                ctx.auth.updateOwnContact(email.getText(), phone.getText());
            }
        })) {
            UiUtil.info(this, "Bilgileriniz güncellendi.");
            refresh();
        }
    }

    private void changePassword() {
        if (UiUtil.run(this, () -> ctx.auth.changePassword(new String(oldPw.getPassword()),
                new String(newPw.getPassword()), new String(newPw2.getPassword())))) {
            oldPw.setText("");
            newPw.setText("");
            newPw2.setText("");
            UiUtil.info(this, "Şifreniz değiştirildi.");
        }
    }
}
