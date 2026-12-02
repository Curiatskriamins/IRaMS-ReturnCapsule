package com.curiats.returncapsule.guard.context;
import com.curiats.returncapsule.guard.context.ServerPacketContext;


public final class ServerPacketContext {
    private static int depth;

    public static void enter() {
        depth++;
    }

    public static void exit() {
        depth = Math.max(0, depth - 1);
    }

    public static boolean inside() {
        return depth > 0;
    }

    public static void reset() {
        depth = 0;
    }

    private ServerPacketContext() {
    }
}
