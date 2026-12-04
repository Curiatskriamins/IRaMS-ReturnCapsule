package com.curiats.returncapsule.client;

import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class OrderMarkShell {
    private static final Field POLYGONS = arrayField(ModelPart.Cube.class, "Polygon");

    private static final Field VERTICES = POLYGONS == null ? null
            : arrayField(POLYGONS.getType().getComponentType(), "Vertex");

    private static final Field POS = VERTICES == null ? null
            : vectorField(VERTICES.getType().getComponentType());

    private static final Field NORMAL = POLYGONS == null ? null
            : vectorField(POLYGONS.getType().getComponentType());

    private static final Map<Object, float[]> PRISTINE =
            Collections.synchronizedMap(new IdentityHashMap<>());

    private static final ThreadLocal<Float> AMOUNT = new ThreadLocal<>();

    private static final ThreadLocal<Boolean> ACTIVE = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private static final java.util.Set<Integer> LOGGED = java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    private record Entry(Vector3f pos, float nx, float ny, float nz) {
    }

    private OrderMarkShell() {
    }

    public static boolean available() {
        return POLYGONS != null && VERTICES != null && POS != null;
    }

    public static void begin(float thickness) {
        AMOUNT.set(thickness);
        ACTIVE.set(Boolean.TRUE);
    }

    public static void end() {
        ACTIVE.remove();
        AMOUNT.remove();
    }

    private static Field arrayField(Class<?> owner, String elementName) {
        if (owner == null) {
            return null;
        }
        for (Field field : owner.getDeclaredFields()) {
            Class<?> type = field.getType();
            if (type.isArray() && !type.getComponentType().isPrimitive()
                    && type.getComponentType().getSimpleName().contains(elementName)) {
                field.setAccessible(true);
                return field;
            }
        }
        return null;
    }

    private static Field vectorField(Class<?> owner) {
        if (owner == null) {
            return null;
        }
        for (Field field : owner.getDeclaredFields()) {
            if (Vector3f.class.isAssignableFrom(field.getType())) {
                field.setAccessible(true);
                return field;
            }
        }
        return null;
    }

    private static List<Object> polygonsOf(Object cube) {
        List<Object> list = new ArrayList<>();
        if (POLYGONS == null) {
            return list;
        }
        try {
            for (Object polygon : (Object[]) POLYGONS.get(cube)) {
                list.add(polygon);
            }
        } catch (Throwable ignored) {
        }
        return list;
    }

    private static List<Object> verticesOf(Object polygon) {
        List<Object> list = new ArrayList<>();
        if (VERTICES == null) {
            return list;
        }
        try {
            for (Object vertex : (Object[]) VERTICES.get(polygon)) {
                list.add(vertex);
            }
        } catch (Throwable ignored) {
        }
        return list;
    }

    private static Vector3f normalOf(Object polygon) {
        if (NORMAL == null) {
            return null;
        }
        try {
            return (Vector3f) NORMAL.get(polygon);
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static List<Entry> entries(Object cube) {
        List<Entry> list = new ArrayList<>();
        for (Object polygon : polygonsOf(cube)) {
            Vector3f normal = normalOf(polygon);
            float nx = normal == null ? 0.0F : normal.x;
            float ny = normal == null ? 0.0F : normal.y;
            float nz = normal == null ? 0.0F : normal.z;
            for (Object vertex : verticesOf(polygon)) {
                try {
                    list.add(new Entry((Vector3f) POS.get(vertex), nx, ny, nz));
                } catch (Throwable ignored) {
                }
            }
        }
        return list;
    }

    private static float[] pristine(Object cube) {
        float[] cached = PRISTINE.get(cube);
        if (cached != null) {
            return cached;
        }
        List<Entry> list = entries(cube);
        float[] data = new float[list.size() * 3];
        for (int i = 0; i < list.size(); i++) {
            Vector3f pos = list.get(i).pos();
            data[i * 3] = pos.x;
            data[i * 3 + 1] = pos.y;
            data[i * 3 + 2] = pos.z;
        }
        PRISTINE.put(cube, data);
        return data;
    }

    public static void apply(Object cube) {
        Float amount = AMOUNT.get();
        if (amount == null || !available() || !Boolean.TRUE.equals(ACTIVE.get())) {
            return;
        }
        float[] base = pristine(cube);
        List<Entry> list = entries(cube);
        if (base.length != list.size() * 3 || list.isEmpty()) {
            return;
        }
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float minZ = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        float maxZ = -Float.MAX_VALUE;
        for (int i = 0; i < list.size(); i++) {
            minX = Math.min(minX, base[i * 3]);
            minY = Math.min(minY, base[i * 3 + 1]);
            minZ = Math.min(minZ, base[i * 3 + 2]);
            maxX = Math.max(maxX, base[i * 3]);
            maxY = Math.max(maxY, base[i * 3 + 1]);
            maxZ = Math.max(maxZ, base[i * 3 + 2]);
        }
        for (int i = 0; i < list.size(); i++) {
            Entry entry = list.get(i);
            Vector3f pos = entry.pos();
            pos.x = push(base[i * 3], minX, maxX, amount, entry.nx());
            pos.y = push(base[i * 3 + 1], minY, maxY, amount, entry.ny());
            pos.z = push(base[i * 3 + 2], minZ, maxZ, amount, entry.nz());
        }
        if (LOGGED.add(System.identityHashCode(cube))) {
            com.curiats.returncapsule.ReturnCapsuleMod.LOGGER.info(
                    "[order_mark] verts={} size=({},{},{}) grow={}",
                    list.size(), maxX - minX, maxY - minY, maxZ - minZ, amount);
        }
    }

    public static void restore(Object cube) {
        float[] base = PRISTINE.get(cube);
        if (base == null) {
            return;
        }
        List<Entry> list = entries(cube);
        if (base.length != list.size() * 3) {
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            Vector3f pos = list.get(i).pos();
            pos.x = base[i * 3];
            pos.y = base[i * 3 + 1];
            pos.z = base[i * 3 + 2];
        }
    }

    private static float push(float value, float min, float max, float grow, float normal) {
        float eps = 1.0E-4F;
        if (max - min < eps) {
            if (normal > eps) {
                return value + grow;
            }
            if (normal < -eps) {
                return value - grow;
            }
            return value;
        }
        if (Math.abs(value - min) < eps) {
            return value - grow;
        }
        if (Math.abs(value - max) < eps) {
            return value + grow;
        }
        return value;
    }
}
