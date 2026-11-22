package com.sanad.demo;

/** One row of the prescription table. */
public class Rx {
    public final String drug, form, dose, notes;
    public final double strengthMg;
    public final int intervalHours;
    public Rx(String drug, double strengthMg, String form, String dose, int intervalHours, String notes) {
        this.drug = drug; this.strengthMg = strengthMg; this.form = form;
        this.dose = dose; this.intervalHours = intervalHours; this.notes = notes;
    }
}
