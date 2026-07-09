package com.atvp.verification.domain.scoring;

public enum Stance {
    SUPPORTS(1.0),
    NEUTRAL(0.0),
    CONTRADICTS(-1.0);

    private final double numericValue;

    Stance(double numericValue) {
        this.numericValue = numericValue;
    }

    public double numericValue() {
        return numericValue;
    }
}
