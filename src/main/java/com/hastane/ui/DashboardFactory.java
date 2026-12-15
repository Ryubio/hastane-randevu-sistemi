package com.hastane.ui;

import com.hastane.AppContext;
import com.hastane.model.Role;
import com.hastane.ui.panels.AuditLogPanel;
import com.hastane.ui.panels.BookAppointmentPanel;
import com.hastane.ui.panels.BranchPanel;
import com.hastane.ui.panels.DoctorCalendarPanel;
import com.hastane.ui.panels.DoctorManagementPanel;
import com.hastane.ui.panels.DoctorSearchPanel;
import com.hastane.ui.panels.NotificationsPanel;
import com.hastane.ui.panels.PatientAppointmentsPanel;
import com.hastane.ui.panels.PatientManagementPanel;
import com.hastane.ui.panels.ProfilePanel;
import com.hastane.ui.panels.SettingsPanel;
import com.hastane.ui.panels.StaffAppointmentsPanel;
import com.hastane.ui.panels.WorkingHoursPanel;
import com.hastane.ui.panels.WorkloadPanel;

import javax.swing.JTabbedPane;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * FACTORY deseni (arayüz tarafı).
 * <p>
 * Rol bazlı ekran kısıtlaması: her rol yalnızca kendi sekmelerini görür. Hangi role hangi
 * sekmelerin üretileceği tek bir yerde tanımlanır; MainFrame rolü bilmeden sadece
 * fabrikadan gelen sekmeleri yerleştirir.
 */
public final class DashboardFactory {

    public record Tab(String title, RefreshablePanel panel) {
    }

    @FunctionalInterface
    private interface TabsCreator {
        List<Tab> create(AppContext ctx, JTabbedPane pane);
    }

    private static final Map<Role, TabsCreator> CREATORS = new EnumMap<>(Role.class);

    static {
        CREATORS.put(Role.PATIENT, DashboardFactory::patientTabs);
        CREATORS.put(Role.DOCTOR, DashboardFactory::doctorTabs);
        CREATORS.put(Role.STAFF, DashboardFactory::staffTabs);
    }

    private DashboardFactory() {
    }

    public static List<Tab> create(Role role, AppContext ctx, JTabbedPane pane) {
        TabsCreator c = CREATORS.get(role);
        if (c == null) {
            throw new IllegalArgumentException("Bu rol için ekran tanımlı değil: " + role);
        }
        return c.create(ctx, pane);
    }

    private static List<Tab> patientTabs(AppContext ctx, JTabbedPane pane) {
        List<Tab> tabs = new ArrayList<>();
        BookAppointmentPanel book = new BookAppointmentPanel(ctx, false);
        tabs.add(new Tab("Randevularım", new PatientAppointmentsPanel(ctx)));
        tabs.add(new Tab("Randevu Al", book));
        tabs.add(new Tab("Doktor Ara", new DoctorSearchPanel(ctx, doctor -> {
            book.preselect(doctor);
            pane.setSelectedIndex(1);
        })));
        tabs.add(new Tab("Bildirimler", new NotificationsPanel(ctx)));
        tabs.add(new Tab("Profilim", new ProfilePanel(ctx)));
        return tabs;
    }

    private static List<Tab> doctorTabs(AppContext ctx, JTabbedPane pane) {
        int me = com.hastane.service.SessionManager.getInstance().getCurrentUser().getId();
        List<Tab> tabs = new ArrayList<>();
        tabs.add(new Tab("Randevu Takvimim", new DoctorCalendarPanel(ctx, me)));
        tabs.add(new Tab("Branş & Çalışma Saatlerim", new WorkingHoursPanel(ctx, me)));
        tabs.add(new Tab("Bildirimler", new NotificationsPanel(ctx)));
        tabs.add(new Tab("Profilim", new ProfilePanel(ctx)));
        return tabs;
    }

    private static List<Tab> staffTabs(AppContext ctx, JTabbedPane pane) {
        List<Tab> tabs = new ArrayList<>();
        tabs.add(new Tab("Randevular", new StaffAppointmentsPanel(ctx)));
        tabs.add(new Tab("Randevu Oluştur", new BookAppointmentPanel(ctx, true)));
        tabs.add(new Tab("Hastalar", new PatientManagementPanel(ctx)));
        tabs.add(new Tab("Doktorlar", new DoctorManagementPanel(ctx)));
        tabs.add(new Tab("Branş & Poliklinik", new BranchPanel(ctx)));
        tabs.add(new Tab("Çalışma Takvimleri", new WorkingHoursPanel(ctx, null)));
        tabs.add(new Tab("Doktor Yoğunluğu", new WorkloadPanel(ctx)));
        tabs.add(new Tab("Sistem Kayıtları", new AuditLogPanel(ctx)));
        tabs.add(new Tab("Ayarlar", new SettingsPanel(ctx)));
        tabs.add(new Tab("Profilim", new ProfilePanel(ctx)));
        return tabs;
    }
}
