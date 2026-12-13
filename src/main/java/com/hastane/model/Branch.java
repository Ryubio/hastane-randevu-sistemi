package com.hastane.model;

import java.util.Objects;

public class Branch implements Entity {

    private Integer id;
    private String name;
    /** Branşa özel randevu süresi (dakika). null ise genel ayar kullanılır. */
    private Integer slotMinutes;

    public Branch() {
    }

    public Branch(Integer id, String name, Integer slotMinutes) {
        this.id = id;
        this.name = name;
        this.slotMinutes = slotMinutes;
    }

    @Override
    public Integer getId() {
        return id;
    }

    @Override
    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getSlotMinutes() {
        return slotMinutes;
    }

    public void setSlotMinutes(Integer slotMinutes) {
        this.slotMinutes = slotMinutes;
    }

    @Override
    public String toString() {
        return name;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Branch b && Objects.equals(id, b.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
