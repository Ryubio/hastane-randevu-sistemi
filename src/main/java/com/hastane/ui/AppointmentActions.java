package com.hastane.ui;

import com.hastane.AppContext;
import com.hastane.model.Appointment;
import com.hastane.model.AppointmentAction;
import com.hastane.model.Patient;
import com.hastane.model.TimeSlot;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.time.LocalDate;
import java.util.Set;

/** Farklı ekranlarda ortak kullanılan randevu işlemleri (detay, iptal, saat güncelleme, durum). */
public final class AppointmentActions {

    private AppointmentActions() {
    }

    public static void showDetail(Component parent, AppContext ctx, Appointment a) {
        UiUtil.run(parent, () -> {
            Appointment fresh = ctx.appointments.getById(a.getId());
            StringBuilder sb = new StringBuilder("<html><table>");
            row(sb, "Randevu No", "#" + fresh.getId());
            row(sb, "Tarih", UiUtil.format(fresh.getDate()) + " (" + com.hastane.model.WorkingHour.dayLabel(fresh.getDate().getDayOfWeek()) + ")");
            row(sb, "Saat", fresh.getStartTime() + " - " + fresh.getEndTime());
            row(sb, "Doktor", fresh.getDoctorName());
            row(sb, "Branş", fresh.getBranchName());
            row(sb, "Durum", "<b>" + fresh.getStatus().getLabel() + "</b>");
            row(sb, "Hasta", fresh.getPatientName() + " (" + fresh.getPatientNo() + ")");
            if (!com.hastane.service.SessionManager.getInstance().hasRole(com.hastane.model.Role.PATIENT)) {
                Patient p = ctx.patients.getById(fresh.getPatientId());
                row(sb, "Telefon", p.getPhone());
                row(sb, "Doğum tarihi", UiUtil.format(p.getBirthDate()));
                row(sb, "Cinsiyet", p.getGender() == null ? "-" : p.getGender());
            }
            row(sb, "Muayene notu", fresh.getNote() == null ? "-" : escape(fresh.getNote()));
            Set<AppointmentAction> actions = ctx.appointments.allowedActions(fresh);
            row(sb, "Yapılabilecek işlemler", actions.isEmpty() ? "-" :
                    String.join(", ", actions.stream().map(AppointmentAction::getLabel).toList()));
            sb.append("</table></html>");
            JOptionPane.showMessageDialog(parent, new JLabel(sb.toString()), "Randevu Detayı", JOptionPane.PLAIN_MESSAGE);
        });
    }

    private static void row(StringBuilder sb, String k, String v) {
        sb.append("<tr><td><b>").append(k).append(":</b></td><td>").append(v).append("</td></tr>");
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace("\n", "<br>");
    }

    public static void cancel(Component parent, AppContext ctx, Appointment a) {
        if (UiUtil.confirm(parent, "#" + a.getId() + " numaralı randevu iptal edilsin mi?\n"
                + UiUtil.format(a.getDate()) + " " + a.getStartTime() + " - " + a.getDoctorName())) {
            if (UiUtil.run(parent, () -> ctx.appointments.cancel(a.getId()))) {
                UiUtil.info(parent, "Randevu iptal edildi. Saat diğer hastalar için boşa çıkarıldı.");
            }
        }
    }

    public static void markArrived(Component parent, AppContext ctx, Appointment a) {
        UiUtil.run(parent, () -> ctx.appointments.markArrived(a.getId()));
    }

    public static void markNoShow(Component parent, AppContext ctx, Appointment a) {
        if (UiUtil.confirm(parent, a.getPatientName() + " randevuya gelmedi olarak işaretlensin mi?")) {
            UiUtil.run(parent, () -> ctx.appointments.markNoShow(a.getId()));
        }
    }

    public static void complete(Component parent, AppContext ctx, Appointment a) {
        String note = editNote(parent, "Muayeneyi Tamamla - Not (isteğe bağlı)", a.getNote());
        if (note != null) {
            UiUtil.run(parent, () -> ctx.appointments.complete(a.getId(), note));
        }
    }

    public static void editNote(Component parent, AppContext ctx, Appointment a) {
        String note = editNote(parent, "Muayene Notu", a.getNote());
        if (note != null) {
            UiUtil.run(parent, () -> ctx.appointments.updateNote(a.getId(), note));
        }
    }

    /** @return girilen not; vazgeçildiyse null */
    private static String editNote(Component parent, String title, String initial) {
        JTextArea area = new JTextArea(initial == null ? "" : initial, 6, 40);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        int r = JOptionPane.showConfirmDialog(parent, new JScrollPane(area), title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        return r == JOptionPane.OK_OPTION ? area.getText() : null;
    }

    /** Aynı doktorun uygun saatlerinden yeni bir saat seçtiren pencere. */
    public static void reschedule(Component parent, AppContext ctx, Appointment a) {
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(parent), "Randevu Saatini Güncelle",
                JDialog.ModalityType.APPLICATION_MODAL);
        JSpinner date = UiUtil.dateSpinner(a.getDate().isBefore(LocalDate.now()) ? LocalDate.now() : a.getDate());
        DefaultListModel<TimeSlot> model = new DefaultListModel<>();
        JList<TimeSlot> list = new JList<>(model);
        list.setVisibleRowCount(10);
        Runnable load = () -> UiUtil.run(dlg, () -> {
            model.clear();
            ctx.schedule.availableSlots(a.getDoctorId(), UiUtil.getDate(date), a.getId()).forEach(model::addElement);
        });
        date.addChangeListener(e -> load.run());
        JButton ok = UiUtil.button("Saati Güncelle", UiUtil.PRIMARY);
        ok.addActionListener(e -> {
            TimeSlot s = list.getSelectedValue();
            if (s == null) {
                UiUtil.warn(dlg, "Lütfen listeden uygun bir saat seçiniz.");
                return;
            }
            if (UiUtil.run(dlg, () -> ctx.appointments.reschedule(a.getId(), UiUtil.getDate(date), s.start()))) {
                UiUtil.info(dlg, "Randevu " + UiUtil.format(UiUtil.getDate(date)) + " " + s.start() + " olarak güncellendi.");
                dlg.dispose();
            }
        });
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        root.add(UiUtil.row(new JLabel("Mevcut: " + UiUtil.format(a.getDate()) + " " + a.getStartTime()
                + "  |  " + a.getDoctorName() + "   Yeni tarih:"), date), BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(list);
        sp.setPreferredSize(new Dimension(420, 220));
        root.add(sp, BorderLayout.CENTER);
        root.add(UiUtil.row(ok), BorderLayout.SOUTH);
        dlg.setContentPane(root);
        dlg.pack();
        dlg.setLocationRelativeTo(parent);
        load.run();
        dlg.setVisible(true);
    }
}
