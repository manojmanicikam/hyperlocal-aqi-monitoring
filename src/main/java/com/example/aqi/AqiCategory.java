package com.example.aqi;

public record AqiCategory(String name, int min, int max, String color, String textColor, String advice) {
    public static AqiCategory from(int aqi) {
        if (aqi <= 50) return new AqiCategory("Good", 0, 50, "#00b050", "#14181f", "Minimal impact expected.");
        if (aqi <= 100) return new AqiCategory("Satisfactory", 51, 100, "#92d050", "#14181f", "May cause minor breathing discomfort to sensitive people.");
        if (aqi <= 200) return new AqiCategory("Moderate", 101, 200, "#ffd400", "#14181f", "May cause breathing discomfort to people with lung disease, asthma or heart disease.");
        if (aqi <= 300) return new AqiCategory("Poor", 201, 300, "#ff9900", "#14181f", "May cause breathing discomfort to some people on prolonged exposure.");
        if (aqi <= 400) return new AqiCategory("Very Poor", 301, 400, "#ff0000", "#ffffff", "May cause respiratory illness on prolonged exposure.");
        return new AqiCategory("Severe", 401, 500, "#c00000", "#ffffff", "May seriously affect health, especially people with existing conditions.");
    }
}
