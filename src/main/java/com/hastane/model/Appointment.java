package com.hastane.model;

import com.hastane.state.AppointmentState;
import com.hastane.state.AppointmentStates;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Set;

/**
 * Randevu varlığı - STATE deseninin "Context" sınıfı.
 * <p>
 * Randevunun davranışı (iptal edilebilir mi, saati değiştirilebilir mi, tamamlanabilir mi)
 * mevcut durumuna göre değişir. Bu kararlar if/switch blokları yerine o anki
 * {@link AppointmentState} nesnesine devredilir; durum geçişlerini de durum nesneleri yapar.
 */
public class Appointment implements Entity {

    private Integer id;
    private int patientId;
    private String patientName;
    private String patientNo;
    private String patientPhone;
    private int doctorId;
    private String doctorName;
    private String branchName;
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    private AppointmentState state = AppointmentStates.of(AppointmentStatus.SCHEDULED);
    private String note;

    // ---- Durum (State) nesnesine devredilen davranışlar ----

    public void markArrived(LocalDateTime now) {
        state.markArrived(this, now);
    }

    public void markNoShow(LocalDateTime now) {
        state.markNoShow(this, now);
    }

    public void complete(LocalDateTime now) {
        state.complete(this, now);
    }

    public void cancel(LocalDateTime now) {
        state.cancel(this, now);
    }

    public void reschedule(LocalDate newDate, LocalTime newStart, LocalTime newEnd, LocalDateTime now) {
        state.reschedule(this, newDate, newStart, newEnd, now);
    }

    public Set<AppointmentAction> allowedActions(LocalDateTime now) {
        return state.allowedActions(this, now);
    }

    public boolean occupiesSlot() {
        return state.occupiesSlot();
    }

    /** Yalnızca durum nesneleri tarafından çağrılmalıdır. */
    public void changeState(AppointmentState newState) {
        this.state = newState;
    }

    /** Yalnızca durum nesneleri tarafından çağrılmalıdır. */
    public void moveTo(LocalDate newDate, LocalTime newStart, LocalTime newEnd) {
        this.date = newDate;
        this.startTime = newStart;
        this.endTime = newEnd;
    }

    public LocalDateTime getStartDateTime() {
        return LocalDateTime.of(date, startTime);
    }

    public AppointmentStatus getStatus() {
        return state.getStatus();
    }

    /** Veritabanından okunan durum değerini uygun State nesnesine çevirir. */
    public void setStatus(AppointmentStatus status) {
        this.state = AppointmentStates.of(status);
    }

    public AppointmentState getState() {
        return state;
    }

    @Override
    public Integer getId() {
        return id;
    }

    @Override
    public void setId(Integer id) {
        this.id = id;
    }

    public int getPatientId() {
        return patientId;
    }

    public void setPatientId(int patientId) {
        this.patientId = patientId;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
    }

    public String getPatientNo() {
        return patientNo;
    }

    public void setPatientNo(String patientNo) {
        this.patientNo = patientNo;
    }

    public String getPatientPhone() {
        return patientPhone;
    }

    public void setPatientPhone(String patientPhone) {
        this.patientPhone = patientPhone;
    }

    public int getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(int doctorId) {
        this.doctorId = doctorId;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public void setDoctorName(String doctorName) {
        this.doctorName = doctorName;
    }

    public String getBranchName() {
        return branchName;
    }

    public void setBranchName(String branchName) {
        this.branchName = branchName;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
