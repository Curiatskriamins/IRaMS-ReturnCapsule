package com.curiats.iramskr.guard.anchor;

import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.guard.position.ForcedDisplacementGuard;
import com.curiats.iramskr.util.NewOrderStorage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Explosion;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AnchorRagdollGuard {
    private static final int PROTECT_TICKS = 5;

    private static final Map<UUID, Long> RIDING_PROTECTION = new ConcurrentHashMap<>();

    private static final Map<Explosion, Set<UUID>> BLAST_RIDERS =
            Collections.synchronizedMap(new WeakHashMap<>());

    public static boolean shouldSuppress(ServerPlayer player, Explosion explosion) {
        if (player == null || explosion == null
                || !ForcedDisplacementGuard.hasGuard(player)
                || !isExternal(player, explosion)) {
            return false;
        }
        return player.isPassenger() || recentlyProtected(player);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onExplosionStart(ExplosionEvent.Start event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        RIDING_PROTECTION.entrySet().removeIf(entry -> entry.getValue() <= level.getGameTime());
        Explosion explosion = event.getExplosion();
        Set<UUID> riders = new HashSet<>();
        for (ServerPlayer player : level.players()) {
            if (player.isPassenger()
                    && ForcedDisplacementGuard.hasGuard(player)
                    && isExternal(player, explosion)) {
                riders.add(player.getUUID());
            }
        }
        if (!riders.isEmpty()) {
            BLAST_RIDERS.put(explosion, riders);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onExplosionDetonate(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Explosion explosion = event.getExplosion();
        Set<UUID> startRiders = BLAST_RIDERS.remove(explosion);
        long until = level.getGameTime() + PROTECT_TICKS;
        for (Entity entity : event.getAffectedEntities()) {
            if (entity instanceof ServerPlayer player
                    && (player.isPassenger()
                            || startRiders != null && startRiders.contains(player.getUUID()))
                    && ForcedDisplacementGuard.hasGuard(player)
                    && isExternal(player, explosion)) {
                RIDING_PROTECTION.merge(player.getUUID(), until, Math::max);
            }
        }
    }

    private static boolean recentlyProtected(ServerPlayer player) {
        Long until = RIDING_PROTECTION.get(player.getUUID());
        if (until == null) {
            return false;
        }
        if (player.level().getGameTime() < until) {
            return true;
        }
        RIDING_PROTECTION.remove(player.getUUID(), until);
        return false;
    }

    private static boolean isExternal(ServerPlayer player, Explosion explosion) {
        return !isPlayerRelated(player, explosion.getExploder())
                && !isPlayerRelated(player, explosion.getDirectSourceEntity())
                && !isPlayerRelated(player, explosion.getIndirectSourceEntity())
                && !isPlayerRelated(player, explosion.getDamageSource());
    }

    private static boolean isPlayerRelated(ServerPlayer player, DamageSource source) {
        return source != null && (isPlayerRelated(player, source.getEntity())
                || isPlayerRelated(player, source.getDirectEntity()));
    }

    private static boolean isPlayerRelated(ServerPlayer player, Entity entity) {
        return isPlayerRelated(player, entity, 0);
    }

    private static boolean isPlayerRelated(ServerPlayer player, Entity entity, int depth) {
        if (entity == null || depth > 3) {
            return false;
        }
        if (entity == player || entity == player.getVehicle()
                || entity.getControllingPassenger() == player
                || entity.getPassengers().contains(player)) {
            return true;
        }
        if (entity instanceof Projectile projectile) {
            return isPlayerRelated(player, projectile.getOwner(), depth + 1);
        }
        if (entity instanceof OwnableEntity ownable
                && player.getUUID().equals(ownable.getOwnerUUID())) {
            return true;
        }
        UUID owner = NewOrderStorage.ownerOf(entity);
        return owner != null && player.getUUID().equals(owner);
    }

    private AnchorRagdollGuard() {
    }
}
