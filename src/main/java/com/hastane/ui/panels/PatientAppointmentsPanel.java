package com.hastane.ui.panels;

import com.hastane.AppContext;
import com.hastane.model.Appointment;
import com.hastane.service.SessionManager;
import com.hastane.ui.AppointmentActions;
import com.hastane.ui.RefreshablePanel;
import com.hastane.ui.SimpleTableModel;
import com.hastane.ui.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import java.awt.BorderLayout;

/** Hasta: aktif randevular (detay, iptal, saat güncelleme) ve geçmiş randevular. */
public class PatientAppointmentsPanel extends RefreshablePanel {

    private final SimpleTableModel<Appointment> upcomingModel = columns();
    private final SimpleTableModel<Appointment> historyModel = columns();
    private final JTable upcoming = new JTable(upcomingModel);
    private final JTable history = new JTable(historyModel);

    public PatientAppointmentsPanel(AppContext ctx) {
        super(ctx);
        JButton detail = UiUtil.button("Detay", null);
        JButton cancel = UiUtil.button("İptal Et", UiUtil.DANGER);
        JButton reschedule = UiUtil.button("Saati Güncelle", UiUtil.PRIMARY);
        detail.addActionListener(e -> withSelected(upcoming, upcomingModel, a -> AppointmentActions.showDetail(this, ctx, a)));
        cancel.addActionListener(e -> withSelected(upcoming, upcomingModel, a -> AppointmentActions.cancel(this, ctx, a)));
        reschedule.addActionListener(e -> withSelected(upcoming, upcomingModel, a -> AppointmentActions.reschedule(this, ctx, a)));

        JPanel top = new JPanel(new BorderLayout());
        top.setBorder(BorderFactory.createTitledBorder("Aktif Randevularım"));
        top.add(UiUtil.scroll(upcoming), BorderLayout.CENTER);
        top.add(UiUtil.row(detail, reschedule, cancel), BorderLayout.SOUTH);

        JButton histDetail = UiUtil.button("Detay", null);
        histDetail.addActionListener(e -> withSelected(history, historyModel, a -> AppointmentActions.showDetail(this, ctx, a)));
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBorder(BorderFactory.createTitledBorder("Geçmiş Randevularım ve Durumları"));
        bottom.add(UiUtil.scroll(history), BorderLayout.CENTER);
        bottom.add(UiUtil.row(histDetail), BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, top, bottom);
        split.setResizeWeight(0.5);
        add(split, BorderLayout.CENTER);
    }

    private static SimpleTableModel<Appointment> columns() {
        return new SimpleTableModel<Appointment>()
                .col("No", Appointment::getId)
                .col("Tarih", a -> UiUtil.format(a.getDate()))
                .col("Saat", a -> a.getStartTime() + " - " + a.getEndTime())
                .col("Doktor", Appointment::getDoctorName)
                .col("Branş", Appointment::getBranchName)
                .col("Durum", a -> a.getStatus().getLabel())
                .col("Not", Appointment::getNote);
    }

    private void withSelected(JTable t, SimpleTableModel<Appointment> m, java.util.function.Consumer<Appointment> c) {
        Appointment a = UiUtil.selected(t, m);
        if (a == null) {
            UiUtil.warn(this, "Lütfen tablodan bir randevu seçiniz.");
            return;
        }
        c.accept(a);
        refresh();
    }

    @Override
    public void refresh() {
        int me = SessionManager.getInstance().requireLoggedIn().getId();
        upcomingModel.setRows(ctx.appointments.upcomingForPatient(me));
        historyModel.setRows(ctx.appointments.historyForPatient(me));
    }
}
