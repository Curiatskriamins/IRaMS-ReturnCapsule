package com.curiats.iramskr.compat.packengine;

import java.lang.reflect.Method;

public final class PackEngineRender {
    private static boolean resolved;
    private static Method renderWorn;

    public static void renderWorn(Object stack, Object entity, Object part, Object model, Object poseStack,
                                  Object buffer, int packedLight) {
        if (!resolve()) {
            return;
        }
        try {
            renderWorn.invoke(null, stack, entity, part, model, poseStack, buffer, packedLight);
        } catch (Throwable ignored) {
        }
    }

    private static boolean resolve() {
        if (resolved) {
            return renderWorn != null;
        }
        resolved = true;
        try {
            Class<?> renderer = Class.forName("com.raiiiden.packengine.client.armor.PackEngineArmorRenderer");
            for (Method method : renderer.getDeclaredMethods()) {
                if (method.getName().equals("renderWorn") && method.getParameterCount() == 7
                        && method.getParameterTypes()[6] == int.class) {
                    renderWorn = method;
                    renderWorn.setAccessible(true);
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        renderWorn = null;
        return false;
    }

    private PackEngineRender() {
    }
}
