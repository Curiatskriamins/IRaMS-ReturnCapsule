package com.curiats.iramskr.client;

public final class BrokenCrystalClientEffect {
    private static final long INVERT_MILLIS = 800L;

    private static volatile long invertUntil;

    public static void invert() {
        invertUntil = System.currentTimeMillis() + INVERT_MILLIS;
    }

    public static boolean inverted() {
        return System.currentTimeMillis() < invertUntil;
    }

    private BrokenCrystalClientEffect() {
    }
}
