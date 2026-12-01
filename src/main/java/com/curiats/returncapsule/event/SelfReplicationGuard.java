package com.curiats.returncapsule.event;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.compat.BossBars;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stops one mob from turning a fight into a self-replication loop.
 *
 * <p>It records where a player recently fought. A new mob of the same type that appears near such a combat point,
 * close to the player and after a short delay, counts as a suspicious "corpse birth". The first three are tolerated;
 * the fourth opens a local 60 second suppression window for that type.</p>
 *
 * <p>No chunks, no per-tick world scans, no remains handling: canceled births are enough because the spawning corpse
 * consumes itself afterwards.</p>
 */
@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SelfReplicationGuard {

    private static final int SUSPICIOUS_LIMIT = 4;

    private static final long COMBAT_WINDOW = 600L;

    private static final long MIN_BIRTH_DELAY = 20L;

    private static final double COMBAT_RADIUS = 12.0D;

    private static final double BIRTH_PLAYER_RADIUS = 24.0D;

    private static final double SUPPRESS_RADIUS = 48.0D;

    private static final long SUPPRESS_TICKS = 1200L;

    private static final int MAX_COMBAT_POINTS = 16;

    private static final String TAG_LOADED_FROM_DISK = "returncapsule_replication_loaded";

    /** Spawn reasons that are normal and must not count as suspicious corpse births. */
    private static final java.util.Set<net.minecraft.world.entity.MobSpawnType> LEGITIMATE_SPAWNS =
            java.util.Set.of(
                    net.minecraft.world.entity.MobSpawnType.NATURAL,
                    net.minecraft.world.entity.MobSpawnType.CHUNK_GENERATION,
                    net.minecraft.world.entity.MobSpawnType.SPAWNER,
                    net.minecraft.world.entity.MobSpawnType.STRUCTURE,
                    net.minecraft.world.entity.MobSpawnType.BREEDING,
                    net.minecraft.world.entity.MobSpawnType.JOCKEY,
                    net.minecraft.world.entity.MobSpawnType.EVENT,
                    net.minecraft.world.entity.MobSpawnType.REINFORCEMENT,
                    net.minecraft.world.entity.MobSpawnType.TRIGGERED,
                    net.minecraft.world.entity.MobSpawnType.BUCKET,
                    net.minecraft.world.entity.MobSpawnType.SPAWN_EGG,
                    net.minecraft.world.entity.MobSpawnType.COMMAND,
                    net.minecraft.world.entity.MobSpawnType.DISPENSER,
                    net.minecraft.world.entity.MobSpawnType.PATROL);

    private record Point(ResourceKey<Level> dimension, Vec3 pos, EntityType<?> type, long tick) {
    }

    private record Key(ResourceKey<Level> dimension, EntityType<?> type) {
    }

    private static final class Combat {
        private long lastHurt;
        private final List<Point> points = new ArrayList<>();
        private final Map<EntityType<?>, Integer> suspicious = new HashMap<>();
        private final Map<EntityType<?>, Long> suspiciousAt = new HashMap<>();
    }

    private static final Map<UUID, Combat> COMBAT = new ConcurrentHashMap<>();

    private static final Map<Key, Long> SUPPRESSED = new ConcurrentHashMap<>();

    private static final Map<UUID, net.minecraft.world.entity.MobSpawnType> SPAWN_TYPES = new ConcurrentHashMap<>();

    @SubscribeEvent
    public static void onFinalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {
        Mob mob = event.getEntity();
        SPAWN_TYPES.put(mob.getUUID(), event.getSpawnType());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide || event.getAmount() <= 0.0F
                || (event.isCancelable() && event.isCanceled())
                || !(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        if (event.getEntity() instanceof Player victim) {
            // The combat point belongs to the attacker's type, because the corpse will revive the attacker's species.
            Entity attacker = event.getSource().getEntity();
            if (attacker != null) {
                recordCombat(victim, level, victim.position(), attacker.getType());
            }
        } else if (event.getSource().getEntity() instanceof Player attacker) {
            recordCombat(attacker, level, event.getEntity().position(), event.getEntity().getType());
        }
    }

    private static void recordCombat(Player player, ServerLevel level, Vec3 pos, EntityType<?> type) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        long now = level.getGameTime();
        Combat combat = COMBAT.computeIfAbsent(serverPlayer.getUUID(), key -> new Combat());
        if (now - combat.lastHurt > COMBAT_WINDOW) {
            combat.points.clear();
            combat.suspicious.clear();
            combat.suspiciousAt.clear();
        }
        combat.lastHurt = now;
        combat.points.add(new Point(level.dimension(), pos, type, now));
        if (combat.points.size() > MAX_COMBAT_POINTS) {
            combat.points.remove(0);
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Mob mob)) {
            return;
        }
        UUID id = mob.getUUID();
        net.minecraft.world.entity.MobSpawnType spawnType = SPAWN_TYPES.remove(id);
        if (event.loadedFromDisk()) {
            mob.getPersistentData().putBoolean(TAG_LOADED_FROM_DISK, true);
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        // Suppression must also refuse command/forced spawns of the suppressed type.
        if (isCandidate(mob) && isSuppressed(level, mob, now)) {
            event.setCanceled(true);
            return;
        }
        if (spawnType != null && LEGITIMATE_SPAWNS.contains(spawnType)) {
            return;
        }
        if (!isCandidate(mob)) {
            return;
        }
        Player owner = findCombatOwner(level, mob, now);
        if (owner == null) {
            return;
        }
        Combat combat = COMBAT.get(owner.getUUID());
        if (combat == null) {
            return;
        }
        Long last = combat.suspiciousAt.get(mob.getType());
        if (last == null || now - last > COMBAT_WINDOW) {
            combat.suspicious.remove(mob.getType());
        }
        combat.suspiciousAt.put(mob.getType(), now);
        int count = combat.suspicious.merge(mob.getType(), 1, Integer::sum);
        if (count >= SUSPICIOUS_LIMIT) {
            combat.suspicious.remove(mob.getType());
            combat.suspiciousAt.remove(mob.getType());
            SUPPRESSED.put(new Key(level.dimension(), mob.getType()), now + SUPPRESS_TICKS);
            event.setCanceled(true);
            ReturnCapsuleMod.LOGGER.info("[replication] suppressed {} in {} (player={})",
                    mob.getType(), level.dimension().location(), owner.getName().getString());
        }
    }

    /** A forced spawn that bypasses the join cancellation is removed on its first tick. */
    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        Entity entity = event.getEntity();
        if (entity.tickCount > 1 || entity.level().isClientSide || !(entity instanceof Mob mob)
                || !(entity.level() instanceof ServerLevel level) || !isCandidate(mob)
                || mob.getPersistentData().getBoolean(TAG_LOADED_FROM_DISK)) {
            return;
        }
        if (isSuppressed(level, mob, level.getGameTime())) {
            entity.discard();
        }
    }

    /** Finds a recent combat point of the same mob type near the birth position. */
    private static Player findCombatOwner(ServerLevel level, Mob mob, long now) {
        Player best = null;
        double bestDistance = Double.MAX_VALUE;
        for (ServerPlayer player : level.players()) {
            Combat combat = COMBAT.get(player.getUUID());
            if (combat == null || now - combat.lastHurt > COMBAT_WINDOW
                    || player.distanceToSqr(mob) > BIRTH_PLAYER_RADIUS * BIRTH_PLAYER_RADIUS) {
                continue;
            }
            for (Point point : combat.points) {
                long age = now - point.tick();
                if (!point.dimension().equals(level.dimension()) || point.type() != mob.getType()
                        || age < MIN_BIRTH_DELAY || age > COMBAT_WINDOW) {
                    continue;
                }
                double distance = point.pos().distanceToSqr(mob.position());
                if (distance <= COMBAT_RADIUS * COMBAT_RADIUS && distance < bestDistance) {
                    best = player;
                    bestDistance = distance;
                }
            }
        }
        return best;
    }

    private static boolean isSuppressed(ServerLevel level, Mob mob, long now) {
        Long until = SUPPRESSED.get(new Key(level.dimension(), mob.getType()));
        if (until == null || now > until) {
            return false;
        }
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(mob) <= SUPPRESS_RADIUS * SUPPRESS_RADIUS) {
                return true;
            }
        }
        return false;
    }

    private static boolean isCandidate(Mob mob) {
        if (mob instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null) {
            return false;
        }
        if (mob instanceof TamableAnimal tame && tame.getOwnerUUID() != null) {
            return false;
        }
        return mob.getType().getCategory() != MobCategory.MISC && !BossBars.hasBar(mob);
    }

    @SubscribeEvent
    public static void cleanup(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        long now = event.getServer().overworld().getGameTime();
        SUPPRESSED.entrySet().removeIf(entry -> entry.getValue() < now);
        COMBAT.entrySet().removeIf(entry -> now - entry.getValue().lastHurt > COMBAT_WINDOW);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        COMBAT.remove(event.getEntity().getUUID());
    }

    private SelfReplicationGuard() {
    }
}
