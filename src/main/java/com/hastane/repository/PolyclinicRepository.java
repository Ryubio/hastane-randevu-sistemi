package com.hastane.repository;

import com.hastane.model.Polyclinic;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class PolyclinicRepository extends AbstractRepository<Polyclinic> {

    @Override
    protected String baseSelect() {
        return "SELECT pc.*, b.name AS branch_name FROM polyclinics pc JOIN branches b ON b.id = pc.branch_id";
    }

    @Override
    protected String idColumn() {
        return "pc.id";
    }

    @Override
    protected String deleteSql() {
        return "DELETE FROM polyclinics WHERE id = ?";
    }

    @Override
    protected String defaultOrderBy() {
        return "ORDER BY b.name, pc.name";
    }

    @Override
    protected Polyclinic mapRow(ResultSet rs) throws SQLException {
        Polyclinic p = new Polyclinic();
        p.setId(rs.getInt("id"));
        p.setName(rs.getString("name"));
        p.setBranchId(rs.getInt("branch_id"));
        p.setBranchName(rs.getString("branch_name"));
        p.setLocation(rs.getString("location"));
        return p;
    }

    @Override
    protected int insert(Polyclinic p) {
        return JdbcHelper.insert("INSERT INTO polyclinics (name, branch_id, location) VALUES (?, ?, ?)",
                p.getName(), p.getBranchId(), p.getLocation());
    }

    @Override
    protected void update(Polyclinic p) {
        JdbcHelper.execute("UPDATE polyclinics SET name = ?, branch_id = ?, location = ? WHERE id = ?",
                p.getName(), p.getBranchId(), p.getLocation(), p.getId());
    }

    public List<Polyclinic> findByBranch(int branchId) {
        return where("pc.branch_id = ?", branchId);
    }

    public boolean nameExists(String name, int branchId, Integer excludeId) {
        return JdbcHelper.count("SELECT COUNT(*) FROM polyclinics WHERE lower(name) = lower(?) AND branch_id = ? AND id <> ?",
                name, branchId, excludeId == null ? -1 : excludeId) > 0;
    }

    public long countByBranch(int branchId) {
        return JdbcHelper.count("SELECT COUNT(*) FROM polyclinics WHERE branch_id = ?", branchId);
    }
}
