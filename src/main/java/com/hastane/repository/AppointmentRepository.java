package com.hastane.repository;

import com.hastane.model.Appointment;
import com.hastane.model.AppointmentStatus;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class AppointmentRepository extends AbstractRepository<Appointment> {

    /** Doktor bazında randevu yoğunluğu satırı. */
    public record DoctorLoad(int doctorId, int total, int completed, int noShow, int cancelled) {
    }

    @Override
    protected String baseSelect() {
        return "SELECT a.*, pu.first_name || ' ' || pu.last_name AS patient_name, p.patient_no, pu.phone AS patient_phone, "
                + "COALESCE(NULLIF(d.title, '') || ' ', '') || du.first_name || ' ' || du.last_name AS doctor_name, "
                + "b.name AS branch_name "
                + "FROM appointments a "
                + "JOIN patients p ON p.user_id = a.patient_id JOIN users pu ON pu.id = a.patient_id "
                + "JOIN doctors d ON d.user_id = a.doctor_id JOIN users du ON du.id = a.doctor_id "
                + "JOIN branches b ON b.id = d.branch_id";
    }

    @Override
    protected String idColumn() {
        return "a.id";
    }

    @Override
    protected String deleteSql() {
        return "DELETE FROM appointments WHERE id = ?";
    }

    @Override
    protected String defaultOrderBy() {
        return "ORDER BY a.appt_date, a.start_time";
    }

    @Override
    protected Appointment mapRow(ResultSet rs) throws SQLException {
        Appointment a = new Appointment();
        a.setId(rs.getInt("id"));
        a.setPatientId(rs.getInt("patient_id"));
        a.setPatientName(rs.getString("patient_name"));
        a.setPatientNo(rs.getString("patient_no"));
        a.setPatientPhone(rs.getString("patient_phone"));
        a.setDoctorId(rs.getInt("doctor_id"));
        a.setDoctorName(rs.getString("doctor_name"));
        a.setBranchName(rs.getString("branch_name"));
        a.setDate(JdbcHelper.date(rs, "appt_date"));
        a.setStartTime(JdbcHelper.time(rs, "start_time"));
        a.setEndTime(JdbcHelper.time(rs, "end_time"));
        a.setStatus(AppointmentStatus.valueOf(rs.getString("status")));
        a.setNote(rs.getString("note"));
        return a;
    }

    @Override
    protected int insert(Appointment a) {
        return JdbcHelper.insert("INSERT INTO appointments (patient_id, doctor_id, appt_date, start_time, end_time, status, note) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                a.getPatientId(), a.getDoctorId(), a.getDate(), a.getStartTime(), a.getEndTime(), a.getStatus(), a.getNote());
    }

    @Override
    protected void update(Appointment a) {
        JdbcHelper.execute("UPDATE appointments SET appt_date = ?, start_time = ?, end_time = ?, status = ?, note = ?, "
                        + "updated_at = datetime('now', 'localtime') WHERE id = ?",
                a.getDate(), a.getStartTime(), a.getEndTime(), a.getStatus(), a.getNote(), a.getId());
    }

    public List<Appointment> findByPatient(int patientId) {
        return query(baseSelect() + " WHERE a.patient_id = ? ORDER BY a.appt_date DESC, a.start_time DESC", patientId);
    }

    public List<Appointment> findByDoctorBetween(int doctorId, LocalDate from, LocalDate to) {
        return where("a.doctor_id = ? AND a.appt_date BETWEEN ? AND ?", doctorId, from, to);
    }

    /** Saati meşgul eden (iptal edilmemiş) randevular. */
    public List<Appointment> findActiveByDoctorAndDate(int doctorId, LocalDate date) {
        return where("a.doctor_id = ? AND a.appt_date = ? AND a.status <> 'CANCELLED'", doctorId, date);
    }

    /** Aynı doktor için aynı tarihte çakışan aktif randevu var mı? */
    public boolean doctorHasConflict(int doctorId, LocalDate date, LocalTime start, LocalTime end, Integer excludeId) {
        return JdbcHelper.count("SELECT COUNT(*) FROM appointments WHERE doctor_id = ? AND appt_date = ? "
                        + "AND status <> 'CANCELLED' AND start_time < ? AND end_time > ? AND id <> ?",
                doctorId, date, end, start, excludeId == null ? -1 : excludeId) > 0;
    }

    /** Hastanın aynı saatte başka bir aktif randevusu var mı? */
    public boolean patientHasConflict(int patientId, LocalDate date, LocalTime start, LocalTime end, Integer excludeId) {
        return JdbcHelper.count("SELECT COUNT(*) FROM appointments WHERE patient_id = ? AND appt_date = ? "
                        + "AND status IN ('SCHEDULED', 'ARRIVED') AND start_time < ? AND end_time > ? AND id <> ?",
                patientId, date, end, start, excludeId == null ? -1 : excludeId) > 0;
    }

    public boolean patientHasScheduledWithDoctorOn(int patientId, int doctorId, LocalDate date, Integer excludeId) {
        return JdbcHelper.count("SELECT COUNT(*) FROM appointments WHERE patient_id = ? AND doctor_id = ? AND appt_date = ? "
                        + "AND status = 'SCHEDULED' AND id <> ?",
                patientId, doctorId, date, excludeId == null ? -1 : excludeId) > 0;
    }

    public List<Appointment> search(LocalDate from, LocalDate to, Integer doctorId, String patientText, AppointmentStatus status) {
        StringBuilder cond = new StringBuilder("a.appt_date BETWEEN ? AND ?");
        List<Object> params = new ArrayList<>(List.of(from, to));
        if (doctorId != null) {
            cond.append(" AND a.doctor_id = ?");
            params.add(doctorId);
        }
        if (patientText != null && !patientText.isBlank()) {
            String like = "%" + patientText.trim().toLowerCase(com.hastane.db.DatabaseManager.TR) + "%";
            cond.append(" AND (lower(pu.first_name || ' ' || pu.last_name) LIKE ? OR lower(p.patient_no) LIKE ?)");
            params.add(like);
            params.add(like);
        }
        if (status != null) {
            cond.append(" AND a.status = ?");
            params.add(status);
        }
        return where(cond.toString(), params.toArray());
    }

    public List<DoctorLoad> loadByDoctor(LocalDate from, LocalDate to) {
        return JdbcHelper.query("SELECT doctor_id, "
                        + "SUM(CASE WHEN status <> 'CANCELLED' THEN 1 ELSE 0 END) AS total, "
                        + "SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END) AS completed, "
                        + "SUM(CASE WHEN status = 'NO_SHOW' THEN 1 ELSE 0 END) AS no_show, "
                        + "SUM(CASE WHEN status = 'CANCELLED' THEN 1 ELSE 0 END) AS cancelled "
                        + "FROM appointments WHERE appt_date BETWEEN ? AND ? GROUP BY doctor_id",
                rs -> new DoctorLoad(rs.getInt("doctor_id"), rs.getInt("total"), rs.getInt("completed"),
                        rs.getInt("no_show"), rs.getInt("cancelled")), from, to);
    }

    public long countByPatient(int patientId) {
        return JdbcHelper.count("SELECT COUNT(*) FROM appointments WHERE patient_id = ?", patientId);
    }

    public boolean existsForDoctorAndPatient(int doctorId, int patientId) {
        return JdbcHelper.count("SELECT COUNT(*) FROM appointments WHERE doctor_id = ? AND patient_id = ?",
                doctorId, patientId) > 0;
    }

    public long countByDoctor(int doctorId) {
        return JdbcHelper.count("SELECT COUNT(*) FROM appointments WHERE doctor_id = ?", doctorId);
    }

    /** Doktorun gelecekteki aktif randevuları (çalışma saati silinirken kontrol için). */
    public List<Appointment> findFutureScheduledByDoctor(int doctorId, LocalDate fromDate) {
        return where("a.doctor_id = ? AND a.appt_date >= ? AND a.status = 'SCHEDULED'", doctorId, fromDate);
    }
}
