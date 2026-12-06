package com.curiats.returncapsule.compat;

import com.curiats.returncapsule.ReturnCapsuleMod;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Some mobs (for example the Faith mod) cancel hurt/setHealth/die in their own mixins and
 * only accept damage through an internal "strike" entry point that temporarily lifts
 * their own protection. This adapter looks for that entry point reflectively and uses it.
 *
 * Lookup is cached per mob class: a miss is cached too, so the scan runs once.
 */
public final class ThirdPartyStrike {
    private static final Map<Class<?>, Method> RESOLVED = new ConcurrentHashMap<>();

    private static final Method MISSING;

    static {
        Method missing = null;
        try {
            missing = ThirdPartyStrike.class.getDeclaredMethod("missing");
        } catch (NoSuchMethodException ignored) {
        }
        MISSING = missing;
    }

    private ThirdPartyStrike() {
    }

    @SuppressWarnings("unused")
    private static void missing() {
    }

    public static boolean strike(LivingEntity target, DamageSource source, float amount) {
        Method method = RESOLVED.computeIfAbsent(target.getClass(),
                type -> resolve(type).orElse(MISSING));
        if (method == null || method == MISSING) {
            return false;
        }
        try {
            Object result = method.invoke(null, target, source, amount);
            return result instanceof Boolean value && value;
        } catch (Throwable throwable) {
            return false;
        }
    }

    private static java.util.Optional<Method> resolve(Class<?> type) {
        for (String className : candidates(type)) {
            try {
                Class<?> holder = Class.forName(className, false, type.getClassLoader());
                Method method = holder.getDeclaredMethod("strikeHurt", LivingEntity.class,
                        DamageSource.class, float.class);
                if (java.lang.reflect.Modifier.isStatic(method.getModifiers())) {
                    method.setAccessible(true);
                    return java.util.Optional.of(method);
                }
            } catch (Throwable ignored) {
            }
        }
        return java.util.Optional.empty();
    }

    private static List<String> candidates(Class<?> type) {
        List<String> names = new ArrayList<>();
        String pkg = type.getPackageName();
        while (!pkg.isEmpty()) {
            names.add(pkg + ".C55");
            names.add(pkg + ".a.C55");
            names.add(pkg + ".api.C55");
            int dot = pkg.lastIndexOf('.');
            if (dot < 0) {
                break;
            }
            pkg = pkg.substring(0, dot);
        }
        return names;
    }
}
