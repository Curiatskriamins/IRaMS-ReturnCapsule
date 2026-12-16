package com.curiats.iramskr.compat.packengine;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.Locale;

public final class PackEngineBoneTracker {
    private static final ThreadLocal<ArrayDeque<Integer>> STACK = ThreadLocal.withInitial(ArrayDeque::new);
    private static final ThreadLocal<Integer> CURRENT = ThreadLocal.withInitial(() -> -1);

    private static boolean resolved;
    private static Method boneAt;
    private static Field boneName;
    private static Field boneParent;

    public static void push(Object model, int boneIndex) {
        STACK.get().push(CURRENT.get());
        CURRENT.set(partFor(model, boneIndex));
    }

    public static void pop() {
        Integer previous = STACK.get().poll();
        CURRENT.set(previous == null ? -1 : previous);
    }

    public static int currentPart() {
        return CURRENT.get();
    }

    private static int partFor(Object model, int boneIndex) {
        if (!resolve() || model == null) {
            return -1;
        }
        try {
            Object bone = boneAt.invoke(model, boneIndex);
            int guard = 0;
            while (bone != null && guard++ < 16) {
                String name = boneName.get(bone).toString().toLowerCase(Locale.ROOT);
                int part = partOf(name);
                if (part >= 0) {
                    return part;
                }
                int parent = boneParent.getInt(bone);
                if (parent < 0) {
                    break;
                }
                bone = boneAt.invoke(model, parent);
            }
        } catch (Throwable ignored) {
        }
        return -1;
    }

    private static int partOf(String name) {
        if (name.contains("head")) {
            return 0;
        }
        if (name.contains("body")) {
            return 1;
        }
        if (name.contains("rightarm")) {
            return 2;
        }
        if (name.contains("leftarm")) {
            return 3;
        }
        if (name.contains("rightleg") || name.contains("rightboot") || name.contains("rightfoot")) {
            return 4;
        }
        if (name.contains("leftleg") || name.contains("leftboot") || name.contains("leftfoot")) {
            return 5;
        }
        return -1;
    }

    private static boolean resolve() {
        if (resolved) {
            return boneAt != null;
        }
        resolved = true;
        try {
            Class<?> model = Class.forName("com.raiiiden.packengine.engine.geo.GeoModel");
            Class<?> bone = Class.forName("com.raiiiden.packengine.engine.geo.GeoBone");
            boneAt = model.getMethod("bone", int.class);
            boneName = bone.getField("name");
            boneParent = bone.getField("parent");
            boneName.setAccessible(true);
            boneParent.setAccessible(true);
            return true;
        } catch (Throwable ignored) {
            boneAt = null;
            return false;
        }
    }

    private PackEngineBoneTracker() {
    }
}
