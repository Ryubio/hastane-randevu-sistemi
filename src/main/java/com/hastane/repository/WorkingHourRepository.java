package com.hastane.repository;

import com.hastane.model.WorkingHour;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.util.List;

public class WorkingHourRepository extends AbstractRepository<WorkingHour> {

    @Override
    protected String baseSelect() {
        return "SELECT * FROM working_hours w";
    }

    @Override
    protected String idColumn() {
        return "w.id";
    }

    @Override
    protected String deleteSql() {
        return "DELETE FROM working_hours WHERE id = ?";
    }

    @Override
    protected String defaultOrderBy() {
        return "ORDER BY w.day_of_week, w.start_time";
    }

    @Override
    protected WorkingHour mapRow(ResultSet rs) throws SQLException {
        return new WorkingHour(rs.getInt("id"), rs.getInt("doctor_id"), DayOfWeek.of(rs.getInt("day_of_week")),
                JdbcHelper.time(rs, "start_time"), JdbcHelper.time(rs, "end_time"));
    }

    @Override
    protected int insert(WorkingHour w) {
        return JdbcHelper.insert("INSERT INTO working_hours (doctor_id, day_of_week, start_time, end_time) VALUES (?, ?, ?, ?)",
                w.getDoctorId(), w.getDayOfWeek().getValue(), w.getStartTime(), w.getEndTime());
    }

    @Override
    protected void update(WorkingHour w) {
        JdbcHelper.execute("UPDATE working_hours SET day_of_week = ?, start_time = ?, end_time = ? WHERE id = ?",
                w.getDayOfWeek().getValue(), w.getStartTime(), w.getEndTime(), w.getId());
    }

    public List<WorkingHour> findByDoctor(int doctorId) {
        return where("w.doctor_id = ?", doctorId);
    }

    public List<WorkingHour> findByDoctorAndDay(int doctorId, DayOfWeek day) {
        return where("w.doctor_id = ? AND w.day_of_week = ?", doctorId, day.getValue());
    }
}
