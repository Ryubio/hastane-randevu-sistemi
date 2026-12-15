package com.hastane;

import com.hastane.db.DataSeeder;
import com.hastane.ui.LoginFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.util.Locale;

/** Uygulama giriş noktası. */
public class Main {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("tr-TR"));
        SwingUtilities.invokeLater(() -> {
            try {
                for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                    if ("Nimbus".equals(info.getName())) {
                        UIManager.setLookAndFeel(info.getClassName());
                    }
                }
            } catch (Exception ignored) {
                // varsayılan görünüm kullanılır
            }
            try {
                AppContext ctx = new AppContext();
                DataSeeder.seedIfEmpty(ctx);
                new LoginFrame(ctx).setVisible(true);
            } catch (RuntimeException e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, "Uygulama başlatılamadı: " + e.getMessage(), "Hata",
                        JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}
