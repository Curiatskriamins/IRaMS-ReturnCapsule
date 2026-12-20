package com.curiats.iramskr.compat;

import com.curiats.iramskr.registry.ModEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class SporeHohlfresserOrderMark {
    private static final Map<Class<?>, Optional<Method>> PARENT_ID_METHODS = new ConcurrentHashMap<>();

    public static boolean isPartOfMarked(LivingEntity entity) {
        Entity current = entity;
        Method method = parentIdMethod(current.getClass());
        for (int depth = 0; depth < 64 && method != null; depth++) {
            int parentId;
            try {
                parentId = (Integer) method.invoke(current);
            } catch (ReflectiveOperationException | RuntimeException exception) {
                return false;
            }
            if (parentId < 0) {
                return false;
            }
            Entity parent = current.level().getEntity(parentId);
            if (!(parent instanceof LivingEntity living)) {
                return false;
            }
            if (living.hasEffect(ModEffects.ORDER_MARK.get())
                    || living.hasEffect(ModEffects.ORDER_MARK_VISUAL.get())) {
                return true;
            }
            current = living;
            method = parentIdMethod(current.getClass());
        }
        return false;
    }

    private static Method parentIdMethod(Class<?> type) {
        return PARENT_ID_METHODS.computeIfAbsent(type, candidate -> {
            try {
                return Optional.of(candidate.getMethod("getParentIntId"));
            } catch (ReflectiveOperationException | RuntimeException exception) {
                return Optional.empty();
            }
        }).orElse(null);
    }

    private SporeHohlfresserOrderMark() {
    }
}
