package dev.fungus.hearts;

public final class HeartLayout {
    public static final int PER_ROW = 10;

    private HeartLayout() {}

    public static float finiteHealth(float value) {
        return Float.isFinite(value) ? Math.max(0, value) : 0;
    }

    public static double count(double points) {
        return Math.ceil(points / 2);
    }

    static double normalCount(double points, int limit) {
        return limit == HeartConfig.UNLIMITED_HEARTS ? count(points) : Math.min(count(points), limit);
    }

    static double normalFill(float health, float capacity, int limit) {
        double points = Math.min(finiteHealth(health), capacity);
        if (limit != HeartConfig.UNLIMITED_HEARTS && capacity > limit * 2) {
            return fill(points, capacity, limit);
        }
        return Math.ceil(points);
    }

    static double fill(double points, double capacity, int limit) {
        if (limit == HeartConfig.UNLIMITED_HEARTS) return points;
        int slots = limit * 2;
        if (capacity <= slots) return Math.min(points, slots);
        if (points == 0) return 0;
        if (points >= capacity) return slots;
        // A living, damaged pool stays at least half a heart short of full.
        return Math.clamp((int) Math.ceil(points * slots / capacity), 1, slots - 1);
    }

    static int fillPoints(long points, long index) {
        return (int) Math.clamp(points - index * 2, 0, 2);
    }

    static long rows(long count) {
        return (count + PER_ROW - 1) / PER_ROW;
    }

    public static int rowHeight(long count) {
        return (int) Math.clamp(12 - rows(count), 3, 11);
    }

    public static float x(int index, int count) {
        int columns = Math.min(PER_ROW, count - index / PER_ROW * PER_ROW);
        return index % PER_ROW * 8 + left(columns);
    }

    static float left(int columns) { return -(columns * 8 + 1) / 2.0f; }
}
