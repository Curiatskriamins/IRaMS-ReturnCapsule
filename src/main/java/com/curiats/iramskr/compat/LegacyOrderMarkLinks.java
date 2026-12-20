package com.curiats.iramskr.compat;

import com.curiats.iramskr.registry.ModEffects;
import com.curiats.iramskr.util.NewOrderStorage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class LegacyOrderMarkLinks {
    private static final Map<Class<?>, Optional<Method>> LEGACY_ACCESSORS = new ConcurrentHashMap<>();
    private static final Map<Class<?>, Optional<Method>> FOLLOWING_METHODS = new ConcurrentHashMap<>();
    private static final double SEARCH_RADIUS = 32.0D;

    public static void propagate(ServerLevel level, LivingEntity root) {
        if (!root.hasEffect(ModEffects.ORDER_MARK.get())) {
            return;
        }
        Object legacy = legacy(root);
        if (legacy == null || followingMethod(legacy.getClass()) == null) {
            return;
        }
        AABB box = root.getBoundingBox().inflate(SEARCH_RADIUS);
        UUID rootId = root.getUUID();
        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (candidate == root || candidate.hasEffect(ModEffects.ORDER_MARK.get())
                    || candidate.hasEffect(ModEffects.ORDER_MARK_VISUAL.get())) {
                continue;
            }
            if (isDescendant(level, candidate, rootId)) {
                NewOrderStorage.markLinkedVisual(level, candidate);
            }
        }
    }

    public static void clearDescendants(ServerLevel level, LivingEntity root) {
        Object legacy = legacy(root);
        if (legacy == null || followingMethod(legacy.getClass()) == null) {
            return;
        }
        AABB box = root.getBoundingBox().inflate(SEARCH_RADIUS);
        UUID rootId = root.getUUID();
        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (candidate == root) {
                continue;
            }
            if (isDescendant(level, candidate, rootId)) {
                NewOrderStorage.clearLinkedVisual(level, candidate);
            }
        }
    }

    private static boolean isDescendant(ServerLevel level, LivingEntity candidate, UUID ancestor) {
        Object legacy = legacy(candidate);
        UUID current = following(legacy);
        for (int depth = 0; depth < 64 && current != null; depth++) {
            if (current.equals(ancestor)) {
                return true;
            }
            Entity parent = level.getEntity(current);
            if (parent == null) {
                return false;
            }
            current = following(legacy(parent));
        }
        return false;
    }

    private static UUID following(Object legacy) {
        if (legacy == null) {
            return null;
        }
        Method method = followingMethod(legacy.getClass());
        if (method == null) {
            return null;
        }
        try {
            Object value = method.invoke(legacy);
            return value instanceof UUID following ? following : null;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return null;
        }
    }

    private static Object legacy(Entity entity) {
        Method method = LEGACY_ACCESSORS.computeIfAbsent(entity.getClass(), type -> {
            try {
                return Optional.of(type.getMethod("mcc$legacy"));
            } catch (ReflectiveOperationException | RuntimeException exception) {
                return Optional.empty();
            }
        }).orElse(null);
        if (method == null) {
            return null;
        }
        try {
            return method.invoke(entity);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return null;
        }
    }

    private static Method followingMethod(Class<?> type) {
        return FOLLOWING_METHODS.computeIfAbsent(type, candidate -> {
            try {
                return Optional.of(candidate.getMethod("getFollowing"));
            } catch (ReflectiveOperationException | RuntimeException exception) {
                return Optional.empty();
            }
        }).orElse(null);
    }

    private LegacyOrderMarkLinks() {
    }
}
