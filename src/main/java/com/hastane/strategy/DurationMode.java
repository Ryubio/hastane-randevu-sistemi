package com.hastane.strategy;

public enum DurationMode {
    FIXED("Sabit süre (tüm doktorlar)"),
    BRANCH("Branş bazında"),
    DOCTOR("Doktor bazında");

    private final String label;

    DurationMode(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
