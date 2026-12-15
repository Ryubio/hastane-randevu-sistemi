package com.hastane.ui;

import com.hastane.AppContext;
import com.hastane.model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;

/** Giriş sonrası ana pencere; sekmeler kullanıcının rolüne göre DashboardFactory tarafından üretilir. */
public class MainFrame extends JFrame {

    private final AppContext ctx;
    private final List<DashboardFactory.Tab> tabs;
    private final JLabel notificationLabel = new JLabel();

    public MainFrame(AppContext ctx, User user) {
        super("Hastane Randevu Sistemi - " + user.getDisplayName() + " [" + user.getRole().getLabel() + "]");
        this.ctx = ctx;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 680));

        JLabel who = new JLabel(user.getDisplayName() + "  •  " + user.getRole().getLabel() + "  •  " + user.getProfileSummary());
        who.setFont(who.getFont().deriveFont(Font.BOLD, 14f));
        who.setForeground(UiUtil.PRIMARY);
        JButton logout = UiUtil.button("Çıkış Yap", UiUtil.DANGER);
        logout.addActionListener(e -> logout());

        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(8, 12, 4, 12));
        header.add(who, BorderLayout.WEST);
        header.add(UiUtil.row(notificationLabel, logout), BorderLayout.EAST);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabs = DashboardFactory.create(user.getRole(), ctx, tabbedPane);
        for (DashboardFactory.Tab t : tabs) {
            tabbedPane.addTab(t.title(), t.panel());
            if (t.panel().listensAppointmentEvents()) {
                ctx.events.subscribe(t.panel());
            }
            UiUtil.run(this, t.panel()::refresh);
        }
        // Sekmeye geçildiğinde veriyi tazele
        tabbedPane.addChangeListener(e -> {
            int i = tabbedPane.getSelectedIndex();
            if (i >= 0) {
                UiUtil.run(this, tabs.get(i).panel()::refresh);
            }
            updateNotificationLabel();
        });
        updateNotificationLabel();

        JPanel root = new JPanel(new BorderLayout());
        root.add(header, BorderLayout.NORTH);
        root.add(tabbedPane, BorderLayout.CENTER);
        setContentPane(root);
        pack();
        setLocationRelativeTo(null);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                detachObservers();
                if (com.hastane.service.SessionManager.getInstance().isLoggedIn()) {
                    System.exit(0);
                }
            }
        });
    }

    private void updateNotificationLabel() {
        long unread = ctx.notifications.unreadCount();
        notificationLabel.setText(unread > 0 ? "🔔 " + unread + " okunmamış bildirim" : "");
        notificationLabel.setForeground(UiUtil.DANGER);
    }

    private void detachObservers() {
        tabs.forEach(t -> ctx.events.unsubscribe(t.panel()));
    }

    private void logout() {
        if (!UiUtil.confirm(this, "Oturumu kapatmak istiyor musunuz?")) {
            return;
        }
        detachObservers();
        ctx.auth.logout();
        dispose();
        new LoginFrame(ctx).setVisible(true);
    }
}
