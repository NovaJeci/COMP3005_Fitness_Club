package models;

public enum MetricType {
    WEIGHT("kg", 20, 400),
    HEIGHT("cm", 50, 260),
    HEART_RATE("bpm", 30, 220),
    BODY_FAT("%", 2, 70);

    private final String unit;
    private final double min;
    private final double max;

    MetricType(String unit, double min, double max) {
        this.unit = unit;
        this.min = min;
        this.max = max;
    }

    public String getUnit() { return unit; }
    public double getMin() { return min; }
    public double getMax() { return max; }
}