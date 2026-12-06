package com.curiats.returncapsule.guard.damage;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.compat.ThirdPartyStrike;
import com.curiats.returncapsule.util.TrueDamage;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Applies the reflected IRaMS hit with a strategy chosen per mob class.
 *
 * Tiers, in order:
 *   OWNER   - attributed to the player, no direct entity (correct kill credit)
 *   NEUTRAL - no entities at all, so "player damage" blacklists no longer match
 *   INJECT  - the mob keeps a per-class black/deny set; IRaMS is inserted into it,
 *             then the neutral hit is retried
 *   HEALTH  - direct health subtraction with manual kill attribution
 *
 * The tier that first reduces health is cached per mob class, so every class is only
 * profiled once and later hits go straight to the working strategy.
 */
public final class DamageBypass {
    public enum Strategy {
        OWNER, STRIKE, NEUTRAL, INJECT, HEALTH
    }

    private static final Strategy[] ORDER = Strategy.values();

    private static final Map<Class<?>, Strategy> RESOLVED = new ConcurrentHashMap<>();

    private static final Set<Class<?>> INJECTING = ConcurrentHashMap.newKeySet();

    private DamageBypass() {
    }

    public static void apply(ServerLevel level, ServerPlayer player, LivingEntity target, float amount) {
        if (amount <= 0.0F || target.isDeadOrDying()) {
            return;
        }
        Class<?> type = target.getClass();
        Strategy preferred = RESOLVED.get(type);
        for (Strategy strategy : ordered(preferred)) {
            if (attempt(strategy, level, player, target, amount)) {
                RESOLVED.put(type, strategy);
                return;
            }
        }
        if (target.getHealth() <= 0.0F || target.isDeadOrDying()) {
            ForcedDeath.kill(target, TrueDamage.neutralIrms(level), player);
            return;
        }
        }

    private static Strategy[] ordered(Strategy preferred) {
        if (preferred == null) {
            return ORDER;
        }
        Strategy[] result = new Strategy[ORDER.length];
        result[0] = preferred;
        int i = 1;
        for (Strategy strategy : ORDER) {
            if (strategy != preferred) {
                result[i++] = strategy;
            }
        }
        return result;
    }

    private static boolean attempt(Strategy strategy, ServerLevel level, ServerPlayer player,
                                   LivingEntity target, float amount) {
        float before = target.getHealth();
        try {
            switch (strategy) {
                case OWNER -> target.hurt(TrueDamage.irms(level, null, player), amount);
                case STRIKE -> ThirdPartyStrike.strike(target, TrueDamage.neutralIrms(level), amount);
                case NEUTRAL -> target.hurt(TrueDamage.neutralIrms(level), amount);
                case INJECT -> {
                    if (!injectDenySets(target)) {
                        return false;
                    }
                    target.hurt(TrueDamage.neutralIrms(level), amount);
                }
                case HEALTH -> {
                    target.setHealth(Math.max(0.0F, before - amount));
                    target.setLastHurtByPlayer(player);
                    target.setLastHurtByMob(player);
                }
                default -> {
                    return false;
                }
            }
        } catch (Throwable throwable) {
            return false;
        }
        return target.isDeadOrDying() || target.getHealth() < before - 0.01F;
    }

    /**
     * Many mobs keep a private set of damage types or source keys they refuse. When the
     * neutral hit was rejected, add IRaMS to every such set found in the class hierarchy.
     */
    private static boolean injectDenySets(LivingEntity target) {
        Class<?> type = target.getClass();
        if (!INJECTING.add(type)) {
            return false;
        }
        try {
            boolean touched = false;
            for (Class<?> current = type; current != null && current != Object.class;
                 current = current.getSuperclass()) {
                for (Field field : current.getDeclaredFields()) {
                    if (Modifier.isStatic(field.getModifiers()) || !Set.class.isAssignableFrom(field.getType())) {
                        continue;
                    }
                    if (!looksLikeDenyList(field.getName())) {
                        continue;
                    }
                    try {
                        field.setAccessible(true);
                        Object value = field.get(target);
                        if (!(value instanceof Set<?> set)) {
                            continue;
                        }
                        touched |= inject(set, target);
                    } catch (Throwable ignored) {
                    }
                }
            }
            return touched;
        } finally {
            INJECTING.remove(type);
        }
    }

    private static boolean inject(Set<?> set, LivingEntity target) {
        if (set.isEmpty()) {
            return false;
        }
        Object sample = set.iterator().next();
        try {
            if (sample instanceof String) {
                addUnchecked(set, "returncapsule:irms");
                addUnchecked(set, "irms");
                return true;
            }
            if (sample instanceof ResourceKey<?>) {
                addUnchecked(set, TrueDamage.IRAMS);
                return true;
            }
            if (sample instanceof DamageSource) {
                if (target.level() instanceof ServerLevel level) {
                    addUnchecked(set, TrueDamage.neutralIrms(level));
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addUnchecked(Set set, Object value) {
        set.add(value);
    }

    private static boolean looksLikeDenyList(String name) {
        String lower = name.toLowerCase();
        return lower.contains("black") || lower.contains("deny") || lower.contains("block")
                || lower.contains("immune") || lower.contains("refuse") || lower.contains("denied")
                || lower.contains("invalid") || lower.contains("guard") || lower.contains("white")
                || lower.contains("allow") || lower.contains("ignore");
    }
}
