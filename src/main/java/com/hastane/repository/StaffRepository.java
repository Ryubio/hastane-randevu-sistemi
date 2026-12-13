package com.hastane.repository;

import com.hastane.model.Role;
import com.hastane.model.Staff;

import java.sql.ResultSet;
import java.sql.SQLException;

public class StaffRepository extends AbstractUserRepository<Staff> {

    @Override
    protected Role role() {
        return Role.STAFF;
    }

    @Override
    protected String baseSelect() {
        return "SELECT u.*, s.department FROM users u JOIN staff s ON s.user_id = u.id";
    }

    @Override
    protected void mapDetails(Staff s, ResultSet rs) throws SQLException {
        s.setDepartment(rs.getString("department"));
    }

    @Override
    protected void insertDetails(Staff s) {
        JdbcHelper.execute("INSERT INTO staff (user_id, department) VALUES (?, ?)", s.getId(), s.getDepartment());
    }

    @Override
    protected void updateDetails(Staff s) {
        JdbcHelper.execute("UPDATE staff SET department = ? WHERE user_id = ?", s.getDepartment(), s.getId());
    }
}
