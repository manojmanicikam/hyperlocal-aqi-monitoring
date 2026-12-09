package com.example.aqi;

import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class AqiService {
    private static final int[][] AQI_BREAKPOINTS = {{0,50},{51,100},{101,200},{201,300},{301,400},{401,500}};

    private record RawStation(String id, String name, String zone, double lat, double lng, double[] values) {}

    private static final List<RawStation> RAW = List.of(
        new RawStation("CHN01","Guindy Industrial Estate","Industrial",13.0067,80.2206,new double[]{78,150,62,38,1.5,28}),
        new RawStation("CHN02","T. Nagar","Traffic",13.0418,80.2341,new double[]{70,128,92,14,2.2,24}),
        new RawStation("CHN03","Adyar","Residential",13.0012,80.2565,new double[]{42,88,38,8,1.0,36}),
        new RawStation("CHN04","Anna Nagar","Residential",13.0850,80.2101,new double[]{58,104,44,9,1.1,40}),
        new RawStation("CHN05","Velachery","Traffic",12.9815,80.2180,new double[]{66,122,88,12,2.0,26}),
        new RawStation("CHN06","Tambaram","Residential",12.9249,80.1000,new double[]{36,70,30,6,0.8,42}),
        new RawStation("CHN07","Manali Industrial Area","Industrial",13.1667,80.2606,new double[]{91,161,72,38,1.5,43}),
        new RawStation("CHN08","Perungudi","Traffic",12.9654,80.2461,new double[]{60,112,85,11,1.9,27}),
        new RawStation("CHN09","Kilpauk","Residential",13.0827,80.2420,new double[]{50,96,41,9,1.0,38}),
        new RawStation("CHN10","Royapuram","Industrial",13.1130,80.2950,new double[]{84,165,66,42,1.7,30}),
        new RawStation("CHN11","Besant Nagar Beach","Background",13.0002,80.2707,new double[]{28,56,18,5,0.6,48}),
        new RawStation("CHN12","Ambattur","Industrial",13.1143,80.1548,new double[]{101,173,74,43,1.5,41})
    );

    public List<Station> getStations() {
        return RAW.stream().map(this::calculate).toList();
    }

    public Optional<Station> getStation(String id) {
        return getStations().stream().filter(s -> s.id().equalsIgnoreCase(id)).findFirst();
    }

    public Map<String, Object> getSummary() {
        List<Station> stations = getStations();
        int average = (int)Math.round(stations.stream().mapToInt(Station::aqi).average().orElse(0));
        Station cleanest = stations.stream().min(Comparator.comparingInt(Station::aqi)).orElseThrow();
        Station mostPolluted = stations.stream().max(Comparator.comparingInt(Station::aqi)).orElseThrow();
        return Map.of("averageAqi", average, "category", AqiCategory.from(average),
                "stationCount", stations.size(), "cleanest", cleanest, "mostPolluted", mostPolluted);
    }

    public Map<String, Object> calculateReading(Map<String, Double> reading) {
        List<Integer> indices = new ArrayList<>();
        List<Map<String, Object>> details = new ArrayList<>();
        int max = -1;
        String dominant = "";
        for (Pollutant p : Pollutant.ALL) {
            Double value = reading.get(p.key());
            if (value == null) continue;
            int index = subIndex(p, value);
            indices.add(index);
            details.add(Map.of("key", p.key(), "name", p.name(), "concentration", value,
                    "unit", p.unit(), "subIndex", index));
            if (index > max) { max = index; dominant = p.name(); }
        }
        if (max < 0) throw new IllegalArgumentException("Provide at least one pollutant concentration.");
        return Map.of("aqi", max, "category", AqiCategory.from(max), "dominantPollutant", dominant,
                "pollutants", details);
    }

    private Station calculate(RawStation raw) {
        List<Double> values = Arrays.stream(raw.values()).boxed().toList();
        List<Integer> indices = new ArrayList<>();
        int max = -1, dominantIndex = 0;
        for (int i = 0; i < Pollutant.ALL.length; i++) {
            int index = subIndex(Pollutant.ALL[i], raw.values()[i]);
            indices.add(index);
            if (index > max) { max = index; dominantIndex = i; }
        }
        return new Station(raw.id(), raw.name(), raw.zone(), raw.lat(), raw.lng(),
                values, indices, max, Pollutant.ALL[dominantIndex].name(), AqiCategory.from(max));
    }

    private int subIndex(Pollutant pollutant, double concentration) {
        if (!Double.isFinite(concentration) || concentration < 0)
            throw new IllegalArgumentException("Pollutant values must be finite and non-negative.");
        double[][] ranges = pollutant.concentrationBreakpoints();
        for (int i = 0; i < ranges.length; i++) {
            double low = ranges[i][0], high = ranges[i][1];
            if (concentration <= high && (i == 0 || concentration >= low)) {
                int aqiLow = AQI_BREAKPOINTS[i][0], aqiHigh = AQI_BREAKPOINTS[i][1];
                return (int)Math.round((aqiHigh - aqiLow) / (high - low) * (concentration - low) + aqiLow);
            }
        }
        return 500;
    }
}
