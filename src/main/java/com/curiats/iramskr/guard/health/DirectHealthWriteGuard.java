package com.curiats.iramskr.guard.health;

public final class DirectHealthWriteGuard {
    private static final ThreadLocal<Integer> DEPTH = ThreadLocal.withInitial(() -> 0);

    public static void enter() {
        DEPTH.set(DEPTH.get() + 1);
    }

    public static void exit() {
        DEPTH.set(Math.max(0, DEPTH.get() - 1));
    }

    public static boolean isAllowed() {
        return DEPTH.get() > 0;
    }

    private DirectHealthWriteGuard() {
    }
}
