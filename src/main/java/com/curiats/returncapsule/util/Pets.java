package com.curiats.returncapsule.util;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Pet checks shared by the standard issue blade and the humanoid's percentage damage.
 *
 * <p>Ownership wins, unless the mob is currently fighting a player. Unowned mobs are only treated as pets when they
 * stay around, follow a player without a combat target and are not hostile. Each entity gets at most five heuristic
 * checks; definite negative evidence locks the answer immediately, while a lack of nearby players does not count.</p>
 */
public final class Pets {

    private static final int MAX_HEURISTIC_ATTEMPTS = 5;

    private static final Map<UUID, Attempt> ATTEMPTS = new ConcurrentHashMap<>();

    private record Attempt(boolean decided, boolean pet, int tries) {
    }

    public static boolean isPet(LivingEntity entity) {
        if (!(entity instanceof Mob mob)) {
            return entity instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null;
        }
        // A mob fighting a player is never treated as a protected pet, not even an owned one.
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

    /** Returns null when there is simply not enough information yet, so no attempt is spent. */
    private static Decision decide(Mob mob) {
        if (mob instanceof Enemy || mob.getTarget() != null) {
            return new Decision(false, true);
        }
        boolean staysAround = mob.isPersistenceRequired() || !mob.removeWhenFarAway(1024.0D);
        if (!staysAround) {
            return new Decision(false, true);
        }
        Player nearest = mob.level().getNearestPlayer(mob, 16.0D);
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
