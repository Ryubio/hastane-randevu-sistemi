package com.hastane.ui.panels;

import com.hastane.AppContext;
import com.hastane.model.Appointment;
import com.hastane.model.Branch;
import com.hastane.model.Doctor;
import com.hastane.model.Patient;
import com.hastane.model.TimeSlot;
import com.hastane.model.WorkingHour;
import com.hastane.service.SessionManager;
import com.hastane.service.ValidationException;
import com.hastane.ui.FormBuilder;
import com.hastane.ui.RefreshablePanel;
import com.hastane.ui.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.LocalDate;
import java.util.stream.Collectors;

/**
 * Randevu oluşturma: branş → doktor → tarih → yalnızca seçilen doktorun uygun saatleri.
 * Personel modunda önce hasta seçilir.
 */
public class BookAppointmentPanel extends RefreshablePanel {

    private final boolean staffMode;
    private final JTextField patientSearch = new JTextField(14);
    private final JComboBox<Patient> patientCombo = new JComboBox<>();
    private final JComboBox<Object> branchCombo = new JComboBox<>();
    private final JComboBox<Doctor> doctorCombo = new JComboBox<>();
    private final JSpinner date = UiUtil.dateSpinner(LocalDate.now().plusDays(1));
    private final JLabel doctorInfo = new JLabel(" ");
    private final DefaultListModel<TimeSlot> slotModel = new DefaultListModel<>();
    private final JList<TimeSlot> slotList = new JList<>(slotModel);
    private final JLabel slotInfo = new JLabel(" ");
    private boolean loading = false;

    public BookAppointmentPanel(AppContext ctx, boolean staffMode) {
        super(ctx);
        this.staffMode = staffMode;

        branchCombo.addActionListener(e -> {
            if (!loading) {
                loadDoctors(null);
            }
        });
        doctorCombo.addActionListener(e -> {
            if (!loading) {
                loadSlots();
            }
        });
        date.addChangeListener(e -> loadSlots());
        slotList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        slotList.setVisibleRowCount(12);

        FormBuilder f = new FormBuilder();
        if (staffMode) {
            JButton find = UiUtil.button("Hasta Bul", null);
            find.addActionListener(e -> UiUtil.run(this, this::searchPatients));
            patientSearch.addActionListener(e -> UiUtil.run(this, this::searchPatients));
            f.add("Hasta (ad / no):", UiUtil.row(patientSearch, find));
            f.add("Hasta:", patientCombo);
        }
        f.add("Branş:", branchCombo).add("Doktor:", doctorCombo).add("Tarih:", date).add("", doctorInfo);

        JButton book = UiUtil.button("Seçili Saate Randevu Al", UiUtil.PRIMARY);
        book.addActionListener(e -> book());

        JPanel left = new JPanel(new BorderLayout());
        left.setBorder(BorderFactory.createTitledBorder("Randevu Bilgileri"));
        left.add(f.build(), BorderLayout.NORTH);

        JPanel right = new JPanel(new BorderLayout(4, 4));
        right.setBorder(BorderFactory.createTitledBorder("Doktorun Uygun Saatleri"));
        JScrollPane sp = new JScrollPane(slotList);
        sp.setPreferredSize(new Dimension(260, 300));
        right.add(slotInfo, BorderLayout.NORTH);
        right.add(sp, BorderLayout.CENTER);
        right.add(UiUtil.row(book), BorderLayout.SOUTH);

        add(UiUtil.title(staffMode ? "Hasta Adına Randevu Oluştur" : "Yeni Randevu Al"), BorderLayout.NORTH);
        add(left, BorderLayout.CENTER);
        add(right, BorderLayout.EAST);
    }

    @Override
    public boolean listensAppointmentEvents() {
        return true; // başka biri saat aldığında liste güncellensin
    }

    @Override
    public void refresh() {
        loading = true;
        Object selBranch = branchCombo.getSelectedItem();
        Doctor selDoctor = (Doctor) doctorCombo.getSelectedItem();
        branchCombo.removeAllItems();
        branchCombo.addItem("Tüm branşlar");
        ctx.branches.listBranches().forEach(branchCombo::addItem);
        if (selBranch != null) {
            branchCombo.setSelectedItem(selBranch);
        }
        loading = false;
        loadDoctors(selDoctor);
    }

    /** Doktor Ara sekmesinden gelen doktoru seçili hale getirir. */
    public void preselect(Doctor d) {
        loading = true;
        for (int i = 0; i < branchCombo.getItemCount(); i++) {
            if (branchCombo.getItemAt(i) instanceof Branch b && b.getId().equals(d.getBranchId())) {
                branchCombo.setSelectedIndex(i);
            }
        }
        loading = false;
        loadDoctors(d);
    }

    private void searchPatients() {
        patientCombo.removeAllItems();
        ctx.patients.search(patientSearch.getText()).stream().filter(Patient::isActive).forEach(patientCombo::addItem);
        if (patientCombo.getItemCount() == 0) {
            UiUtil.warn(this, "Aramaya uygun aktif hasta bulunamadı.");
        }
    }

    private void loadDoctors(Doctor keep) {
        loading = true;
        doctorCombo.removeAllItems();
        Integer branchId = branchCombo.getSelectedItem() instanceof Branch b ? b.getId() : null;
        for (Doctor d : ctx.doctors.listActiveByBranch(branchId)) {
            doctorCombo.addItem(d);
            if (keep != null && keep.getId().equals(d.getId())) {
                doctorCombo.setSelectedItem(d);
            }
        }
        loading = false;
        loadSlots();
    }

    private void loadSlots() {
        slotModel.clear();
        Doctor d = (Doctor) doctorCombo.getSelectedItem();
        if (d == null) {
            doctorInfo.setText(" ");
            slotInfo.setText("Önce doktor seçiniz.");
            return;
        }
        UiUtil.run(this, () -> {
            String hours = ctx.schedule.listWorkingHours(d.getId()).stream()
                    .collect(Collectors.groupingBy(WorkingHour::getDayOfWeek, java.util.TreeMap::new,
                            Collectors.mapping(h -> h.getStartTime() + "-" + h.getEndTime(), Collectors.joining(", "))))
                    .entrySet().stream().map(en -> WorkingHour.shortDayLabel(en.getKey()) + " " + en.getValue())
                    .collect(Collectors.joining(" | "));
            doctorInfo.setText("<html><div style='width:520px'>" + d.getProfileSummary() + "<br>Randevu süresi: "
                    + ctx.schedule.slotMinutes(d) + " dk<br>Çalışma: " + (hours.isEmpty() ? "tanımlı değil" : hours) + "</html>");
            LocalDate day = UiUtil.getDate(date);
            ctx.schedule.availableSlots(d.getId(), day, null).forEach(slotModel::addElement);
            slotInfo.setText(slotModel.isEmpty()
                    ? UiUtil.format(day) + " için uygun saat yok."
                    : UiUtil.format(day) + ": " + slotModel.size() + " uygun saat");
        });
    }

    private void book() {
        UiUtil.run(this, () -> {
            Doctor d = (Doctor) doctorCombo.getSelectedItem();
            TimeSlot s = slotList.getSelectedValue();
            int patientId;
            if (staffMode) {
                Patient p = (Patient) patientCombo.getSelectedItem();
                if (p == null) {
                    throw new ValidationException("Önce hastayı arayıp seçiniz.");
                }
                patientId = p.getId();
            } else {
                patientId = SessionManager.getInstance().getCurrentUser().getId();
            }
            if (d == null || s == null) {
                throw new ValidationException("Doktor ve listeden uygun bir saat seçiniz.");
            }
            Appointment a = ctx.appointments.book(patientId, d.getId(), UiUtil.getDate(date), s.start());
            UiUtil.info(this, "Randevunuz oluşturuldu.\n" + UiUtil.format(a.getDate()) + " " + a.getStartTime()
                    + " - " + a.getEndTime() + "\n" + a.getDoctorName() + " (" + a.getBranchName() + ")");
            loadSlots();
        });
    }
}
