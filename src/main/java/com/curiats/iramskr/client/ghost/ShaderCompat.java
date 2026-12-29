package com.curiats.iramskr.client.ghost;

import java.lang.reflect.Method;

public final class ShaderCompat {
    private static boolean resolved;
    private static Object iris;
    private static Method shaderPackInUse;
    private static Method renderingShadowPass;

    private ShaderCompat() {
    }

    private static synchronized void resolve() {
        if (resolved) {
            return;
        }
        resolved = true;
        for (String name : new String[]{"net.irisshaders.iris.Iris", "net.coderbot.iris.Iris"}) {
            try {
                Class<?> type = Class.forName(name);
                Object instance = type.getMethod("getInstance").invoke(null);
                Method inUse = type.getMethod("isShaderPackInUse");
                Method shadowPass = null;
                try {
                    shadowPass = type.getMethod("isRenderingShadowPass");
                } catch (NoSuchMethodException ignored) {
                }
                iris = instance;
                shaderPackInUse = inUse;
                renderingShadowPass = shadowPass;
                return;
            } catch (Throwable ignored) {
            }
        }
    }

    public static boolean shaderPackInUse() {
        resolve();
        if (iris != null && shaderPackInUse != null) {
            try {
                return Boolean.TRUE.equals(shaderPackInUse.invoke(iris));
            } catch (Throwable ignored) {
                return false;
            }
        }
        return false;
    }

    public static boolean isShadowPass() {
        resolve();
        if (iris != null && renderingShadowPass != null) {
            try {
                return Boolean.TRUE.equals(renderingShadowPass.invoke(iris));
            } catch (Throwable ignored) {
                return false;
            }
        }
        return false;
    }
}
