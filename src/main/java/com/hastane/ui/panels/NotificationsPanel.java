package com.hastane.ui.panels;

import com.hastane.AppContext;
import com.hastane.model.Notification;
import com.hastane.ui.RefreshablePanel;
import com.hastane.ui.SimpleTableModel;
import com.hastane.ui.UiUtil;

import javax.swing.JButton;
import javax.swing.JTable;
import java.awt.BorderLayout;

/** Observer tarafından üretilen bildirimlerin listesi. */
public class NotificationsPanel extends RefreshablePanel {

    private final SimpleTableModel<Notification> model = new SimpleTableModel<Notification>()
            .col("Durum", n -> n.isRead() ? "Okundu" : "YENİ")
            .col("Tarih", Notification::getCreatedAt)
            .col("Mesaj", Notification::getMessage);

    public NotificationsPanel(AppContext ctx) {
        super(ctx);
        JTable table = new JTable(model);
        JButton read = UiUtil.button("Tümünü Okundu İşaretle", UiUtil.PRIMARY);
        read.addActionListener(e -> UiUtil.run(this, () -> {
            ctx.notifications.markAllRead();
            refresh();
        }));
        add(UiUtil.title("Bildirimlerim"), BorderLayout.NORTH);
        add(UiUtil.scroll(table), BorderLayout.CENTER);
        add(UiUtil.row(read), BorderLayout.SOUTH);
        table.getColumnModel().getColumn(0).setMaxWidth(80);
        table.getColumnModel().getColumn(1).setPreferredWidth(140);
        table.getColumnModel().getColumn(1).setMaxWidth(160);
    }

    @Override
    public void refresh() {
        model.setRows(ctx.notifications.listMine());
    }
}
