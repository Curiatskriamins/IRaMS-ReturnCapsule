package com.curiats.returncapsule.util;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

public final class Pets {
    private static final int MAX_HEURISTIC_ATTEMPTS = 5;

    private static final double NEAREST_PLAYER_RADIUS = 16.0D;

    private static final Map<UUID, Attempt> ATTEMPTS = new ConcurrentHashMap<>();

    private record Attempt(boolean decided, boolean pet, int tries) {
    }

    public static boolean isPet(LivingEntity entity) {
        if (!(entity instanceof Mob mob)) {
            return entity instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null;
        }

        if (mob.getTarget() instanceof Player) {
            return false;
        }
        if (mob instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null) {
            return true;
        }
        Attempt attempt = ATTEMPTS.get(entity.getUUID());
        if (attempt != null && attempt.decided()) {
            return attempt.pet();
        }
        Decision decision = decide(mob);
        if (decision == null) {
            return false;
        }
        int tries = attempt == null ? 1 : attempt.tries() + 1;
        boolean decided = decision.pet() || !decision.definite() || tries >= MAX_HEURISTIC_ATTEMPTS;
        ATTEMPTS.put(entity.getUUID(), new Attempt(decided, decision.pet(), tries));
        return decision.pet();
    }

    public static boolean isOwnedBy(LivingEntity entity, Player player) {
        return entity instanceof OwnableEntity ownable
                && ownable.getOwnerUUID() != null
                && ownable.getOwnerUUID().equals(player.getUUID());
    }

    public static void forget(UUID id) {
        ATTEMPTS.remove(id);
    }

    private record Decision(boolean pet, boolean definite) {
    }

    private static Decision decide(Mob mob) {
        if (mob instanceof Enemy || mob.getTarget() != null) {
            return new Decision(false, true);
        }
        boolean staysAround = mob.isPersistenceRequired() || !mob.removeWhenFarAway(1024.0D);
        if (!staysAround) {
            return new Decision(false, true);
        }
        Player nearest = mob.level().getNearestPlayer(mob, NEAREST_PLAYER_RADIUS);
        if (nearest == null) {
            return null;
        }
        var navTarget = mob.getNavigation().getTargetPos();
        if (navTarget == null) {
            return null;
        }
        if (navTarget.distToCenterSqr(nearest.getX(), nearest.getY(), nearest.getZ()) <= 36.0D) {
            return new Decision(true, true);
        }
        return null;
    }

    private Pets() {
    }
}
