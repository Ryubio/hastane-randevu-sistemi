package com.hastane.model;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.Locale;

/** Doktorun haftanın bir gününe ait çalışma aralığı. */
public class WorkingHour implements Entity {

    private Integer id;
    private int doctorId;
    private DayOfWeek dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;

    public WorkingHour() {
    }

    public WorkingHour(Integer id, int doctorId, DayOfWeek day, LocalTime start, LocalTime end) {
        this.id = id;
        this.doctorId = doctorId;
        this.dayOfWeek = day;
        this.startTime = start;
        this.endTime = end;
    }

    public boolean covers(LocalTime start, LocalTime end) {
        return !start.isBefore(startTime) && !end.isAfter(endTime);
    }

    public boolean overlaps(WorkingHour other) {
        return dayOfWeek == other.dayOfWeek
                && startTime.isBefore(other.endTime) && other.startTime.isBefore(endTime);
    }

    public long durationMinutes() {
        return java.time.Duration.between(startTime, endTime).toMinutes();
    }

    public static String dayLabel(DayOfWeek d) {
        String s = d.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("tr-TR"));
        return s.substring(0, 1).toUpperCase(Locale.forLanguageTag("tr-TR")) + s.substring(1);
    }

    private static final String[] SHORT = {"Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz"};

    public static String shortDayLabel(DayOfWeek d) {
        return SHORT[d.getValue() - 1];
    }

    @Override
    public Integer getId() {
        return id;
    }

    @Override
    public void setId(Integer id) {
        this.id = id;
    }

    public int getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(int doctorId) {
        this.doctorId = doctorId;
    }

    public DayOfWeek getDayOfWeek() {
        return dayOfWeek;
    }

    public void setDayOfWeek(DayOfWeek dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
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
}
