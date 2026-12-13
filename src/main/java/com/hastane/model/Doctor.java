package com.hastane.model;

public class Doctor extends User {

    private Integer branchId;
    private String branchName;
    private Integer polyclinicId;
    private String polyclinicName;
    private String title = "Dr.";
    /** Doktora özel randevu süresi (dakika). null ise branş/genel ayar kullanılır. */
    private Integer slotMinutes;

    @Override
    public Role getRole() {
        return Role.DOCTOR;
    }

    @Override
    public String getDisplayName() {
        return (title == null || title.isBlank() ? "" : title + " ") + getFullName();
    }

    @Override
    public String getProfileSummary() {
        return "Branş: " + branchName + (polyclinicName != null ? " / Poliklinik: " + polyclinicName : "");
    }

    public Integer getBranchId() {
        return branchId;
    }

    public void setBranchId(Integer branchId) {
        this.branchId = branchId;
    }

    public String getBranchName() {
        return branchName;
    }

    public void setBranchName(String branchName) {
        this.branchName = branchName;
    }

    public Integer getPolyclinicId() {
        return polyclinicId;
    }

    public void setPolyclinicId(Integer polyclinicId) {
        this.polyclinicId = polyclinicId;
    }

    public String getPolyclinicName() {
        return polyclinicName;
    }

    public void setPolyclinicName(String polyclinicName) {
        this.polyclinicName = polyclinicName;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Integer getSlotMinutes() {
        return slotMinutes;
    }

    public void setSlotMinutes(Integer slotMinutes) {
        this.slotMinutes = slotMinutes;
    }
}
