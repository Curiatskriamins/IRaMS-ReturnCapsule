package com.curiats.iramskr.compat;

import java.lang.reflect.Method;

public final class SpatialGuiCompat {
    private static boolean resolved;
    private static Method firstPersonMode;

    public static boolean isFirstPersonMode() {
        if (!resolved) {
            resolved = true;
            try {
                Class<?> api = Class.forName("org.tastytrash.spatialGUI.api.SpatialGUIAPI");
                firstPersonMode = api.getMethod("isFirstPersonMode");
            } catch (Throwable ignored) {
                firstPersonMode = null;
            }
        }
        if (firstPersonMode == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(firstPersonMode.invoke(null));
        } catch (Throwable ignored) {
            return false;
        }
    }

    private SpatialGuiCompat() {
    }
}
