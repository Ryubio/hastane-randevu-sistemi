package com.hastane.model;

import java.time.LocalDate;

public class Patient extends User {

    private String patientNo;
    private LocalDate birthDate;
    private String gender;
    private String address;

    @Override
    public Role getRole() {
        return Role.PATIENT;
    }

    @Override
    public String getDisplayName() {
        return getFullName() + " (" + patientNo + ")";
    }

    @Override
    public String getProfileSummary() {
        return "Hasta No: " + patientNo;
    }

    public String getPatientNo() {
        return patientNo;
    }

    public void setPatientNo(String patientNo) {
        this.patientNo = patientNo;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }
}
