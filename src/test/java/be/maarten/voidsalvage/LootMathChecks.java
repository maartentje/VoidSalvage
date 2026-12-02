package be.maarten.voidsalvage;

/** Dependency-free checks, run by Gradle's lootMathTest task. */
public final class LootMathChecks {
    private static void close(double actual, double expected) {
        if (Math.abs(actual - expected) > 1e-10 || !Double.isFinite(actual)) throw new AssertionError(actual + " != " + expected);
    }
    private static void expect(boolean condition) { if (!condition) throw new AssertionError(); }
    public static void main(String[] args) {
        expect(NetCatchMath.interval(60, 1200, 0) == 60);
        expect(NetCatchMath.interval(60, 1200, Math.nextDown(1.0)) == 1200);
        expect(NetCatchMath.interval(60, 60, 0.4) == 60);
        close(NetCatchMath.averageInterval(60, 60), 60);
        close(NetCatchMath.averageInterval(60, 61), 60.75);
        close(NetCatchMath.averagePerMinute(60, 60), 20);
        expect(SalvageNetClearanceMath.count(10, -64, 319, 5, y -> true) == 5);
        expect(SalvageNetClearanceMath.count(10, -64, 319, 5, y -> y != 6) == 2);
        expect(SalvageNetClearanceMath.count(-60, -64, 319, 5, y -> true) == 5);
        expect(SalvageNetClearanceMath.count(-63, -64, 319, 5, y -> { throw new AssertionError(); }) == 5);
        expect(SalvageNetClearanceMath.count(10, -64, 319, 0, y -> { throw new AssertionError(); }) == 0);
        expect(SalvageNetClearanceMath.count(-62, -64, 319, 5, y -> {
            expect(y == -64);
            return true;
        }) == 5);
        expect(SalvageNetClearanceMath.count(-62, -64, 319, 5, y -> false) == 0);
        expect(SalvageNetClearanceMath.count(-60, -64, 319, 5, y -> y != -64) == 2);
        double[] shallow = {75, 20, 4, 1}, deep = {25, 30, 30, 15};
        boolean[] all = {true, true, true, true};
        close(LootMath.depth(128, 128, -59), 0);
        close(LootMath.depth(200, 128, -59), 0);
        close(LootMath.depth(-59, 128, -59), 1);
        close(LootMath.depth(-100, 128, -59), 1);
        double[] above = LootMath.probabilities(LootMath.depth(200, 128, -59), shallow, deep, all);
        double[] endpoint = LootMath.probabilities(LootMath.depth(128, 128, -59), shallow, deep, all);
        double[] below = LootMath.probabilities(LootMath.depth(100, 128, -59), shallow, deep, all);
        for (int i = 0; i < 4; i++) close(above[i], endpoint[i]);
        close(endpoint[0], 0.75); close(endpoint[1], 0.20); close(endpoint[2], 0.04); close(endpoint[3], 0.01);
        expect(below[0] < endpoint[0] && below[1] > endpoint[1] && below[2] > endpoint[2] && below[3] > endpoint[3]);
        close(LootMath.depth(64, 64, -59), 0);
        close(LootMath.depth(-59, 64, -59), 1);
        close(LootMath.depth(500, 64, -59), 0);
        close(LootMath.depth(-500, 64, -59), 1);
        close(LootMath.depth(2.5, 64, -59), 0.5);
        expect(Double.isNaN(LootMath.depth(0, -59, 64)));
        double[] middle = LootMath.probabilities(0.5, shallow, deep, all);
        close(middle[0], 0.5); close(middle[1], 0.25); close(middle[2], 0.17); close(middle[3], 0.08);
        double[] excluded = LootMath.probabilities(0, shallow, deep, new boolean[]{false, true, true, false});
        close(excluded[0], 0); close(excluded[1], 20.0 / 24); close(excluded[2], 4.0 / 24); close(excluded[3], 0);
        expect(LootMath.selectRarity(middle, 0.0) == 0);
        expect(LootMath.selectRarity(middle, 0.51) == 1);
        expect(LootMath.selectRarity(middle, 0.76) == 2);
        expect(LootMath.selectRarity(middle, 0.99) == 3);
        expect(LootMath.selectRarity(LootMath.probabilities(0, new double[4], deep, all), 0.5) == -1);
        expect(LootMath.selectRarity(LootMath.probabilities(0, shallow, deep, new boolean[4]), 0.5) == -1);
        expect(LootMath.selectRarity(LootMath.probabilities(Double.NaN, shallow, deep, all), 0.5) == -1);
        expect(LootMath.selectRarity(LootMath.probabilities(0, new double[]{-1, 0, 0, 0}, deep, all), 0.5) == -1);
        expect(LootMath.selectRarity(LootMath.probabilities(0, new double[]{Double.NaN, 0, 0, 0}, deep, all), 0.5) == -1);
        System.out.println("LootMath checks passed");
    }
}
