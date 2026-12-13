package com.hastane.repository;

import com.hastane.model.Branch;

import java.sql.ResultSet;
import java.sql.SQLException;

public class BranchRepository extends AbstractRepository<Branch> {

    @Override
    protected String baseSelect() {
        return "SELECT * FROM branches b";
    }

    @Override
    protected String idColumn() {
        return "b.id";
    }

    @Override
    protected String deleteSql() {
        return "DELETE FROM branches WHERE id = ?";
    }

    @Override
    protected String defaultOrderBy() {
        return "ORDER BY b.name";
    }

    @Override
    protected Branch mapRow(ResultSet rs) throws SQLException {
        return new Branch(rs.getInt("id"), rs.getString("name"), JdbcHelper.nullableInt(rs, "slot_minutes"));
    }

    @Override
    protected int insert(Branch b) {
        return JdbcHelper.insert("INSERT INTO branches (name, slot_minutes) VALUES (?, ?)", b.getName(), b.getSlotMinutes());
    }

    @Override
    protected void update(Branch b) {
        JdbcHelper.execute("UPDATE branches SET name = ?, slot_minutes = ? WHERE id = ?", b.getName(), b.getSlotMinutes(), b.getId());
    }

    public boolean nameExists(String name, Integer excludeId) {
        return JdbcHelper.count("SELECT COUNT(*) FROM branches WHERE lower(name) = lower(?) AND id <> ?",
                name, excludeId == null ? -1 : excludeId) > 0;
    }
}
