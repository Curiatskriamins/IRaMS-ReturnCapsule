package com.curiats.returncapsule.guard.damage;
import com.curiats.returncapsule.guard.damage.HealthAccess;


import net.minecraft.world.entity.LivingEntity;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class HealthAccess {
    private record Adapter(Method getHealth, Method setHealth, Method getMax, Method setMax) {
    }

    private static final Map<Class<?>, Optional<Adapter>> CACHE = new ConcurrentHashMap<>();

    private HealthAccess() {
    }

    private static Adapter find(LivingEntity entity) {
        return CACHE.computeIfAbsent(entity.getClass(), HealthAccess::findFor).orElse(null);
    }

    private static Optional<Adapter> findFor(Class<?> type) {
        Method get = getter(type, "get_health");
        Method set = setter(type, "set_health");
        Method getMax = getter(type, "getMax_Health");
        Method setMax = setter(type, "setMax_Health");
        if (get == null || getMax == null) {
            return Optional.empty();
        }
        if (!numeric(get.getReturnType()) || !numeric(getMax.getReturnType())) {
            return Optional.empty();
        }
        return Optional.of(new Adapter(get, set, getMax, setMax));
    }

    private static Method getter(Class<?> type, String name) {
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            try {
                Method method = current.getDeclaredMethod(name);
                if (method.getParameterCount() == 0) {
                    method.setAccessible(true);
                    return method;
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static Method setter(Class<?> type, String name) {
        Class<?>[] candidates = {double.class, float.class, int.class, long.class};
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            for (Class<?> parameter : candidates) {
                try {
                    Method method = current.getDeclaredMethod(name, parameter);
                    method.setAccessible(true);
                    return method;
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static boolean numeric(Class<?> type) {
        return type == float.class || type == double.class || type == int.class || type == long.class;
    }

    private static Float invoke(Method method, LivingEntity entity) {
        if (method == null) {
            return null;
        }
        try {
            Object value = method.invoke(entity);
            return value instanceof Number number ? number.floatValue() : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean invokeSetter(Method method, LivingEntity entity, float value) {
        if (method == null) {
            return false;
        }
        try {
            Class<?> parameter = method.getParameterTypes()[0];
            if (parameter == double.class) {
                method.invoke(entity, (double) value);
            } else if (parameter == float.class) {
                method.invoke(entity, value);
            } else if (parameter == int.class) {
                method.invoke(entity, (int) value);
            } else if (parameter == long.class) {
                method.invoke(entity, (long) value);
            } else {
                return false;
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean hasCustom(LivingEntity entity) {
        return find(entity) != null;
    }

    public static float getMax(LivingEntity entity) {
        Adapter adapter = find(entity);
        Float value = adapter == null ? null : invoke(adapter.getMax(), entity);
        if (value == null || !Float.isFinite(value) || value <= 0.0F) {
            return entity.getMaxHealth();
        }
        return value;
    }

    public static float getCurrent(LivingEntity entity) {
        Adapter adapter = find(entity);
        Float value = adapter == null ? null : invoke(adapter.getHealth(), entity);
        if (value == null || !Float.isFinite(value)) {
            return entity.getHealth();
        }
        return value;
    }

    public static void setMax(LivingEntity entity, float max) {
        Adapter adapter = find(entity);
        if (adapter != null && adapter.setMax() != null) {
            invokeSetter(adapter.setMax(), entity, Math.max(0.0F, max));
        }
    }

    public static void setCurrent(LivingEntity entity, float health) {
        Adapter adapter = find(entity);
        if (adapter != null && adapter.setHealth() != null) {
            invokeSetter(adapter.setHealth(), entity, Math.max(0.0F, health));
            return;
        }
        entity.setHealth(Math.max(0.0F, health));
    }

    public static void reduceMax(LivingEntity entity, float amount) {
        Adapter adapter = find(entity);
        if (adapter == null || adapter.setMax() == null || amount <= 0.0F) {
            return;
        }
        float current = getMax(entity);
        float next = Math.max(1.0F, current - amount);
        invokeSetter(adapter.setMax(), entity, next);
        float currentHealth = getCurrent(entity);
        if (currentHealth > next) {
            setCurrent(entity, next);
        }
    }

    public static void enforceCeiling(LivingEntity entity, float ceiling) {
        if (getCurrent(entity) > ceiling) {
            setCurrent(entity, Math.max(0.0F, ceiling));
        }
    }
}
