package com.example.aqi;

import java.util.List;

public record Station(
    String id, String name, String zone, double latitude, double longitude,
    List<Double> values, List<Integer> subIndices, int aqi,
    String dominantPollutant, AqiCategory category
) {}
