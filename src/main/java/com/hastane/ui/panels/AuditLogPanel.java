package com.hastane.ui.panels;

import com.hastane.AppContext;
import com.hastane.model.AuditEntry;
import com.hastane.ui.RefreshablePanel;
import com.hastane.ui.SimpleTableModel;
import com.hastane.ui.UiUtil;

import javax.swing.JTable;
import java.awt.BorderLayout;

/** Personel: AuditLogObserver'ın kaydettiği randevu olayları. */
public class AuditLogPanel extends RefreshablePanel {

    private final SimpleTableModel<AuditEntry> model = new SimpleTableModel<AuditEntry>()
            .col("Zaman", AuditEntry::createdAt)
            .col("Olay", AuditEntry::eventType)
            .col("İşlemi Yapan", AuditEntry::actor)
            .col("Açıklama", AuditEntry::description);

    public AuditLogPanel(AppContext ctx) {
        super(ctx);
        JTable table = new JTable(model);
        add(UiUtil.title("Sistem Kayıtları (son 300 randevu olayı)"), BorderLayout.NORTH);
        add(UiUtil.scroll(table), BorderLayout.CENTER);
        table.getColumnModel().getColumn(3).setPreferredWidth(600);
    }

    @Override
    public void refresh() {
        model.setRows(ctx.appointments.recentAudit(300));
    }
}
