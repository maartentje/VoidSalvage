package be.maarten.voidsalvage;

/** Timing for round(sqrt(U) * (max - min)), with U uniform on [0, 1). */
public final class NetCatchMath {
    private NetCatchMath() {}

    public static int interval(int min, int max, double random) {
        return min + (int) Math.round(Math.sqrt(random) * (max - min));
    }

    public static double averageInterval(int min, int max) {
        int range = max - min;
        return range == 0 ? min : min + 2.0 * range / 3.0 + 1.0 / (12.0 * range);
    }

    public static double averagePerMinute(int min, int max) {
        return 1200.0 / averageInterval(min, max);
    }
}
