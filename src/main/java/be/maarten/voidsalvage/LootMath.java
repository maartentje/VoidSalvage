package be.maarten.voidsalvage;

/** Pure math for depth interpolation and rarity-first probability normalization. */
public final class LootMath {
    private LootMath() {}

    public static double depth(double y, int shallowY, int deepY) {
        if (!Double.isFinite(y) || shallowY <= deepY) return Double.NaN;
        return Math.clamp(((double) shallowY - y) / ((double) shallowY - deepY), 0.0, 1.0);
    }

    public static double[] probabilities(double depth, double[] shallow, double[] deep, boolean[] available) {
        double[] result = new double[shallow.length];
        if (!Double.isFinite(depth) || depth < 0 || depth > 1 || shallow.length != deep.length || shallow.length != available.length) return result;
        double total = 0;
        for (int i = 0; i < result.length; i++) {
            if (!Double.isFinite(shallow[i]) || !Double.isFinite(deep[i]) || shallow[i] < 0 || deep[i] < 0) return new double[shallow.length];
            if (available[i]) result[i] = shallow[i] * (1 - depth) + deep[i] * depth;
            total += result[i];
        }
        if (!Double.isFinite(total) || total <= 0) return new double[shallow.length];
        for (int i = 0; i < result.length; i++) result[i] /= total;
        return result;
    }

    /** Returns -1 for an empty distribution; tolerates floating-point rounding at the upper edge. */
    public static int selectRarity(double[] probabilities, double roll) {
        if (!Double.isFinite(roll) || roll < 0 || roll >= 1) return -1;
        int lastPositive = -1;
        for (int i = 0; i < probabilities.length; i++) {
            if (!Double.isFinite(probabilities[i]) || probabilities[i] < 0) return -1;
            if (probabilities[i] > 0) lastPositive = i;
            roll -= probabilities[i];
            if (roll < 0) return i;
        }
        return lastPositive;
    }
}
