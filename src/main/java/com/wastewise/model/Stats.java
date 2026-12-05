package com.wastewise.model;

public class Stats {
    public long donations;      // completed donations
    public double meals;        // approx. meals served (1 kg = 4 meals)
    public double kg;           // kilograms donated
    public double servings;     // servings donated
    public int activeDonors, activeNgos, openListings;
    public String mealsFmt() { return String.format("%,d", Math.round(meals)); }
}
