package com.hastane.repository;

import com.hastane.model.Doctor;
import com.hastane.model.Role;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class DoctorRepository extends AbstractUserRepository<Doctor> {

    @Override
    protected Role role() {
        return Role.DOCTOR;
    }

    @Override
    protected String baseSelect() {
        return "SELECT u.*, d.branch_id, d.polyclinic_id, d.title, d.slot_minutes, b.name AS branch_name, "
                + "pc.name AS polyclinic_name FROM users u JOIN doctors d ON d.user_id = u.id "
                + "JOIN branches b ON b.id = d.branch_id LEFT JOIN polyclinics pc ON pc.id = d.polyclinic_id";
    }

    @Override
    protected void mapDetails(Doctor d, ResultSet rs) throws SQLException {
        d.setBranchId(rs.getInt("branch_id"));
        d.setBranchName(rs.getString("branch_name"));
        d.setPolyclinicId(JdbcHelper.nullableInt(rs, "polyclinic_id"));
        d.setPolyclinicName(rs.getString("polyclinic_name"));
        d.setTitle(rs.getString("title"));
        d.setSlotMinutes(JdbcHelper.nullableInt(rs, "slot_minutes"));
    }

    @Override
    protected void insertDetails(Doctor d) {
        JdbcHelper.execute("INSERT INTO doctors (user_id, branch_id, polyclinic_id, title, slot_minutes) VALUES (?, ?, ?, ?, ?)",
                d.getId(), d.getBranchId(), d.getPolyclinicId(), d.getTitle(), d.getSlotMinutes());
    }

    @Override
    protected void updateDetails(Doctor d) {
        JdbcHelper.execute("UPDATE doctors SET branch_id = ?, polyclinic_id = ?, title = ?, slot_minutes = ? WHERE user_id = ?",
                d.getBranchId(), d.getPolyclinicId(), d.getTitle(), d.getSlotMinutes(), d.getId());
    }

    /**
     * Ad/soyad metnine ve isteğe bağlı branşa göre arama.
     *
     * @param onlyActive true ise pasif doktorlar listelenmez (hasta ekranları için)
     */
    public List<Doctor> search(String text, Integer branchId, boolean onlyActive) {
        StringBuilder cond = new StringBuilder("(lower(u.first_name) LIKE ? OR lower(u.last_name) LIKE ? "
                + "OR lower(u.first_name || ' ' || u.last_name) LIKE ?)");
        String like = "%" + (text == null ? "" : text.trim().toLowerCase(com.hastane.db.DatabaseManager.TR)) + "%";
        List<Object> params = new ArrayList<>(List.of(like, like, like));
        if (branchId != null) {
            cond.append(" AND d.branch_id = ?");
            params.add(branchId);
        }
        if (onlyActive) {
            cond.append(" AND u.active = 1");
        }
        return where(cond.toString(), params.toArray());
    }

    public long countByBranch(int branchId) {
        return JdbcHelper.count("SELECT COUNT(*) FROM doctors WHERE branch_id = ?", branchId);
    }

    public long countByPolyclinic(int polyclinicId) {
        return JdbcHelper.count("SELECT COUNT(*) FROM doctors WHERE polyclinic_id = ?", polyclinicId);
    }
}
