package com.hastane.repository;

import com.hastane.model.Patient;
import com.hastane.model.Role;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class PatientRepository extends AbstractUserRepository<Patient> {

    @Override
    protected Role role() {
        return Role.PATIENT;
    }

    @Override
    protected String baseSelect() {
        return "SELECT u.*, p.patient_no, p.birth_date, p.gender, p.address "
                + "FROM users u JOIN patients p ON p.user_id = u.id";
    }

    @Override
    protected void mapDetails(Patient p, ResultSet rs) throws SQLException {
        p.setPatientNo(rs.getString("patient_no"));
        p.setBirthDate(JdbcHelper.date(rs, "birth_date"));
        p.setGender(rs.getString("gender"));
        p.setAddress(rs.getString("address"));
    }

    @Override
    protected void insertDetails(Patient p) {
        JdbcHelper.execute("INSERT INTO patients (user_id, patient_no, birth_date, gender, address) VALUES (?, ?, ?, ?, ?)",
                p.getId(), p.getPatientNo(), p.getBirthDate(), p.getGender(), p.getAddress());
    }

    @Override
    protected void updateDetails(Patient p) {
        JdbcHelper.execute("UPDATE patients SET patient_no = ?, birth_date = ?, gender = ?, address = ? WHERE user_id = ?",
                p.getPatientNo(), p.getBirthDate(), p.getGender(), p.getAddress(), p.getId());
    }

    /** Ad, soyad, hasta numarası veya ad+soyad birleşimine göre arama. */
    public List<Patient> search(String text) {
        String like = "%" + (text == null ? "" : text.trim().toLowerCase(com.hastane.db.DatabaseManager.TR)) + "%";
        return where("(lower(u.first_name) LIKE ? OR lower(u.last_name) LIKE ? OR lower(p.patient_no) LIKE ? "
                + "OR lower(u.first_name || ' ' || u.last_name) LIKE ?)", like, like, like, like);
    }

    public Optional<Patient> findByPatientNo(String no) {
        return queryOne(baseSelect() + " WHERE upper(p.patient_no) = upper(?)", no);
    }

    public boolean patientNoExists(String no, Integer excludeId) {
        return JdbcHelper.count("SELECT COUNT(*) FROM patients WHERE upper(patient_no) = upper(?) AND user_id <> ?",
                no, excludeId == null ? -1 : excludeId) > 0;
    }

    public String nextPatientNo() {
        long max = JdbcHelper.count("SELECT COALESCE(MAX(CAST(substr(patient_no, 2) AS INTEGER)), 100000) FROM patients "
                + "WHERE patient_no GLOB 'P[0-9]*'");
        return "P" + (max + 1);
    }
}
