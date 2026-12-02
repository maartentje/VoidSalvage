package be.maarten.voidsalvage;

import java.util.function.IntPredicate;

/** Pure bounds and consecutive-air logic used by the server clearance check. */
public final class SalvageNetClearanceMath {
    private SalvageNetClearanceMath() {}

    public static int count(int controllerY, int minY, int maxY, int required, IntPredicate isAir) {
        int clear = 0;
        for (long y = (long) controllerY - 2; clear < required && y <= maxY; y--) {
            if (y < minY) return required;
            if (!isAir.test((int) y)) break;
            clear++;
        }
        return clear;
    }
}
