package com.hastane.ui;

import com.hastane.AppContext;
import com.hastane.model.Patient;
import com.hastane.model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Font;

/** Giriş ekranı: kullanıcı adı / e-posta / hasta no + şifre. Hastalar buradan kayıt olabilir. */
public class LoginFrame extends JFrame {

    private final AppContext ctx;
    private final JTextField loginField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);

    public LoginFrame(AppContext ctx) {
        super("Hastane Randevu Sistemi - Giriş");
        this.ctx = ctx;
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JLabel header = new JLabel("Hastane Randevu Yönetim Sistemi", SwingConstants.CENTER);
        header.setFont(header.getFont().deriveFont(Font.BOLD, 20f));
        header.setForeground(UiUtil.PRIMARY);
        header.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));

        JButton loginBtn = UiUtil.button("Giriş Yap", UiUtil.PRIMARY);
        JButton registerBtn = UiUtil.button("Hasta Kaydı Oluştur", null);
        loginBtn.addActionListener(e -> doLogin());
        passwordField.addActionListener(e -> doLogin());
        registerBtn.addActionListener(e -> doRegister());

        JPanel form = new FormBuilder()
                .add("Kullanıcı adı / E-posta / Hasta No:", loginField)
                .add("Şifre:", passwordField)
                .build();

        JPanel demo = new JPanel(new BorderLayout());
        demo.setBorder(BorderFactory.createTitledBorder("Örnek hesaplar"));
        demo.add(UiUtil.hint("<html>Personel: <b>personel</b> / Personel123<br>"
                + "Doktor: <b>dr.ayse</b> / Doktor123 &nbsp;(dr.mehmet, dr.zeynep ...)<br>"
                + "Hasta: <b>hasta</b> veya <b>P100001</b> / Hasta123</html>"));

        JPanel center = new JPanel(new BorderLayout(8, 8));
        center.setBorder(BorderFactory.createEmptyBorder(8, 24, 8, 24));
        center.add(form, BorderLayout.CENTER);
        center.add(UiUtil.row(loginBtn, registerBtn), BorderLayout.SOUTH);

        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));
        root.add(header, BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);
        JPanel south = new JPanel(new BorderLayout());
        south.setBorder(BorderFactory.createEmptyBorder(0, 24, 0, 24));
        south.add(demo);
        root.add(south, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(loginBtn);
        pack();
        setLocationRelativeTo(null);
    }

    private void doLogin() {
        UiUtil.run(this, () -> {
            User u = ctx.auth.login(loginField.getText(), new String(passwordField.getPassword()));
            passwordField.setText("");
            dispose();
            new MainFrame(ctx, u).setVisible(true);
        });
    }

    private void doRegister() {
        PatientFormDialog dlg = new PatientFormDialog(this, ctx, null, PatientFormDialog.Mode.SELF_REGISTER);
        dlg.setVisible(true);
        Patient p = dlg.getResult();
        if (p != null) {
            loginField.setText(p.getUsername());
            UiUtil.info(this, "Kaydınız oluşturuldu. Hasta numaranız: " + p.getPatientNo()
                    + "\nKullanıcı adınız veya hasta numaranızla giriş yapabilirsiniz.");
        }
    }
}
