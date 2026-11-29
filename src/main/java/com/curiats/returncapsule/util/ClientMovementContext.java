package com.curiats.returncapsule.util;

/** Marks the client's own movement update, so only external motion writes are treated as pulls. */
public final class ClientMovementContext {

    private static int depth;

    public static void enter() {
        depth++;
    }

    public static void exit() {
        depth = Math.max(0, depth - 1);
    }

    public static void reset() {
        depth = 0;
    }

    public static boolean inside() {
        return depth > 0;
    }

    private ClientMovementContext() {
    }
}
