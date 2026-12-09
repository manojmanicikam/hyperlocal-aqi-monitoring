package com.example.aqi;

public record Pollutant(String key, String name, String unit, double[][] concentrationBreakpoints) {
    public static final Pollutant[] ALL = {
        new Pollutant("pm25", "PM2.5", "µg/m³", new double[][]{{0,30},{31,60},{61,90},{91,120},{121,250},{251,380}}),
        new Pollutant("pm10", "PM10", "µg/m³", new double[][]{{0,50},{51,100},{101,250},{251,350},{351,430},{431,510}}),
        new Pollutant("no2", "NO₂", "µg/m³", new double[][]{{0,40},{41,80},{81,180},{181,280},{281,400},{401,520}}),
        new Pollutant("so2", "SO₂", "µg/m³", new double[][]{{0,40},{41,80},{81,380},{381,800},{801,1600},{1601,2100}}),
        new Pollutant("co", "CO", "mg/m³", new double[][]{{0,1},{1.1,2},{2.1,10},{10.1,17},{17.1,34},{34.1,50}}),
        new Pollutant("o3", "O₃", "µg/m³", new double[][]{{0,50},{51,100},{101,168},{169,208},{209,748},{749,1000}})
    };
}
