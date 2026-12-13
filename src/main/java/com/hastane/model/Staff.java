package com.hastane.model;

public class Staff extends User {

    private String department;

    @Override
    public Role getRole() {
        return Role.STAFF;
    }

    @Override
    public String getDisplayName() {
        return getFullName() + " (Personel)";
    }

    @Override
    public String getProfileSummary() {
        return "Birim: " + (department == null ? "-" : department);
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }
}
