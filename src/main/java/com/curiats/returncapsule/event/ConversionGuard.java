package com.curiats.returncapsule.event;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.util.AnchorField;
import com.curiats.returncapsule.util.MobDespawnContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Input-first conversion protection. Effects that drive a conversion are refused/purged inside the field. A fallback
 * only rolls back a pair that is actually observed: a new mob of unknown origin immediately next to an old mob that is
 * removed within the same window. A lone summon is never deleted.
 */
@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ConversionGuard {

    private static final double PAIR_RADIUS = 2.0D;

    private static final long CANDIDATE_TTL = 20L;

    private static final long RESTORE_DELAY = 2L;

    private static final long RESTORE_TIMEOUT = 100L;

    private static final int MAX_ROLLBACKS = 3;

    private static final long ROLLBACK_WINDOW = 400L;

    private static final String TAG_RESTORED = "returncapsule_conversion_restored";

    /** Only mod-created spawns (no finalizeSpawn) are fallback candidates; normal summoners are left alone. */
    private static final Set<MobSpawnType> NORMAL_SPAWNS = Set.of(
            MobSpawnType.NATURAL, MobSpawnType.CHUNK_GENERATION, MobSpawnType.SPAWNER,
            MobSpawnType.STRUCTURE, MobSpawnType.BREEDING, MobSpawnType.JOCKEY,
            MobSpawnType.EVENT, MobSpawnType.TRIGGERED, MobSpawnType.BUCKET,
            MobSpawnType.SPAWN_EGG, MobSpawnType.COMMAND, MobSpawnType.DISPENSER,
            MobSpawnType.PATROL, MobSpawnType.REINFORCEMENT, MobSpawnType.MOB_SUMMONED,
            MobSpawnType.CONVERSION);

    private record Candidate(ServerLevel level, double x, double y, double z, long tick, UUID newEntity,
            UUID oldEntity) {
    }

    private record Pending(ServerLevel level, long tick) {
    }

    private record Respawn(ServerLevel level, CompoundTag tag, long tick, long expires) {
    }

    private record Rollback(int count, long last) {
    }

    private static final List<Candidate> CANDIDATES = new ArrayList<>();

    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private static final Map<UUID, Respawn> RESPAWNS = new HashMap<>();

    private static final Map<UUID, Rollback> ROLLBACKS = new HashMap<>();

    private static final Map<UUID, Respawn> PRE_CONVERSION = new HashMap<>();

    private static int bypass;

    public static boolean bypassing() {
        return bypass > 0;
    }

    public static void runBypassed(Runnable action) {
        bypass++;
        try {
            action.run();
        } finally {
            bypass--;
        }
    }

    public static boolean isProtectedMob(Mob mob) {
        return mob.getType().getCategory() != MobCategory.MISC;
    }

    /** Any positive/neutral effect on a mob is a possible conversion input; harmful effects are left alone. */
    public static boolean blocksEffect(LivingEntity entity, MobEffectInstance instance) {
        if (!(entity instanceof Mob) || instance == null
                || !(entity.level() instanceof ServerLevel level)
                || !AnchorField.covers(level, entity.position())) {
            return false;
        }
        return instance.getEffect().getCategory() != net.minecraft.world.effect.MobEffectCategory.HARMFUL;
    }

    // ---------------------------------------------------------------------
    // Primary layer
    // ---------------------------------------------------------------------

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)
                || !AnchorField.covers(level, event.getEntity().position())) {
            return;
        }
        MobEffectInstance instance = event.getEffectInstance();
        if (instance == null) {
            return;
        }
        if (blocksEffect(event.getEntity(), instance)) {
            event.setResult(Event.Result.DENY);
        }
    }

    // ---------------------------------------------------------------------
    // Fallback: only remove a replacement when the paired old mob is actually removed
    // ---------------------------------------------------------------------

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || event.getLevel().isClientSide()
                || !(event.getEntity() instanceof Mob mob)
                || !(event.getLevel() instanceof ServerLevel level)
                || !isProtectedMob(mob)) {
            return;
        }
        if (mob.getPersistentData().getBoolean(TAG_RESTORED)) {
            mob.getPersistentData().remove(TAG_RESTORED);
            return;
        }
        if (isEffectSpawn(level, mob)
                && (mob.getSpawnType() == null || mob.getSpawnType() == MobSpawnType.CONVERSION)) {
            PENDING.put(mob.getUUID(), new Pending(level, level.getGameTime()));
            return;
        }
        if (mob.getSpawnType() != null && NORMAL_SPAWNS.contains(mob.getSpawnType())) {
            return;
        }
        boolean inField = AnchorField.covers(level, mob.position());
        Mob paired = findPairedOldMob(level, mob);
        if (paired == null) {
            return;
        }
        // The replacement may have been spawned just outside the field, or the old host may be the side inside it.
        if (!inField && !AnchorField.covers(level, paired.position())) {
            return;
        }
        // No immediate removal: the candidate is only consumed if the paired host is actually removed in the window.
        CANDIDATES.add(new Candidate(level, mob.getX(), mob.getY(), mob.getZ(),
                level.getGameTime(), mob.getUUID(), paired.getUUID()));
    }

    /** Called by the setRemoved mixin for the removal step of a conversion. */
    public static void onRemoved(Entity entity, Entity.RemovalReason reason) {
        if (!(reason == Entity.RemovalReason.DISCARDED
                || reason == Entity.RemovalReason.UNLOADED_WITH_PLAYER)
                || bypassing() || MobDespawnContext.inside()
                || !(entity instanceof Mob mob) || !(mob.level() instanceof ServerLevel level)
                || mob.isRemoved() || mob.isDeadOrDying() || mob.getHealth() <= 0.0F
                || !isProtectedMob(mob) || !AnchorField.covers(level, mob.position())) {
            return;
        }
        Candidate candidate = takeCandidateNear(level, mob.getX(), mob.getY(), mob.getZ(), mob.getUUID());
        if (candidate == null) {
            return; // ordinary cleanup: no paired replacement
        }
        long now = level.getGameTime();
        Rollback rollback = ROLLBACKS.get(mob.getUUID());
        if (rollback == null || now - rollback.last() > ROLLBACK_WINDOW) {
            rollback = new Rollback(0, now);
        }
        if (rollback.count() >= MAX_ROLLBACKS) {
            ReturnCapsuleMod.LOGGER.debug("[conversion] giving up rollback for {} (too many attempts)", mob.getType());
            return;
        }
        Respawn pre = PRE_CONVERSION.remove(mob.getUUID());
        CompoundTag tag = pre != null ? pre.tag().copy() : null;
        if (tag == null) {
            tag = new CompoundTag();
            mob.saveWithoutId(tag);
        }
        tag.remove("Passengers");
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        if (id == null) {
            return;
        }
        tag.putString("id", id.toString());
        RESPAWNS.put(mob.getUUID(), new Respawn(level, tag, now + RESTORE_DELAY, now + RESTORE_TIMEOUT));
        ROLLBACKS.put(mob.getUUID(), new Rollback(rollback.count() + 1, now));
        PENDING.put(candidate.newEntity(), new Pending(level, now));
    }

    /** Snapshot taken before Mob.convertTo copies equipment; used by the fallback restore. */
    public static void capturePreConversion(Mob mob) {
        if (mob.level().isClientSide || !(mob.level() instanceof ServerLevel level)
                || !AnchorField.covers(level, mob.position()) || !isProtectedMob(mob)) {
            return;
        }
        CompoundTag tag = new CompoundTag();
        mob.saveWithoutId(tag);
        tag.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString());
        PRE_CONVERSION.put(mob.getUUID(), new Respawn(level, tag, level.getGameTime(), level.getGameTime() + 100L));
    }

    private static Mob findPairedOldMob(ServerLevel level, Mob mob) {
        AABB box = mob.getBoundingBox().inflate(PAIR_RADIUS);
        for (Mob other : level.getEntitiesOfClass(Mob.class, box)) {
            if (other != mob && other.isAlive() && !other.isRemoved()
                    && isProtectedMob(other)
                    && Math.abs(other.getY() - mob.getY()) <= 8.0D) {
                return other;
            }
        }
        return null;
    }

    private static boolean isEffectSpawn(ServerLevel level, Entity entity) {
        LivingEntity owner = com.curiats.returncapsule.util.EffectTickContext.current();
        if (owner == null || owner.level() != level || !(entity instanceof Mob mob)) {
            return false;
        }
        if (!AnchorField.covers(level, owner.position()) && !AnchorField.covers(level, mob.position())) {
            return false;
        }
        return mob.distanceToSqr(owner) <= 64.0D;
    }

    private static Candidate takeCandidateNear(ServerLevel level, double x, double y, double z, UUID oldEntity) {
        long now = level.getGameTime();
        Iterator<Candidate> iterator = CANDIDATES.iterator();
        while (iterator.hasNext()) {
            Candidate candidate = iterator.next();
            if (candidate.level() != level || now - candidate.tick() > CANDIDATE_TTL) {
                iterator.remove();
                continue;
            }
            double dx = candidate.x() - x;
            double dy = candidate.y() - y;
            double dz = candidate.z() - z;
            if (candidate.oldEntity().equals(oldEntity)
                    && dx * dx + dy * dy + dz * dz <= PAIR_RADIUS * PAIR_RADIUS) {
                iterator.remove();
                return candidate;
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        long now = event.getServer().overworld().getGameTime();
        CANDIDATES.removeIf(candidate -> now - candidate.tick() > CANDIDATE_TTL);
        PRE_CONVERSION.entrySet().removeIf(entry -> now - entry.getValue().tick() > 100L);
        ROLLBACKS.entrySet().removeIf(entry -> now - entry.getValue().last() > ROLLBACK_WINDOW);

        // Never call discard() while iterating RESPAWNS: it can call onRemoved and insert into this map.
        List<UUID> restored = new ArrayList<>();
        for (Map.Entry<UUID, Respawn> entry : RESPAWNS.entrySet()) {
            Respawn respawn = entry.getValue();
            long levelNow = respawn.level().getGameTime();
            if (levelNow < respawn.tick()) {
                continue;
            }
            if (respawn.level().getEntity(entry.getKey()) != null) {
                if (levelNow > respawn.expires()) {
                    restored.add(entry.getKey());
                }
                continue;
            }
            CompoundTag tag = respawn.tag().copy();
            tag.putBoolean(TAG_RESTORED, true);
            Entity entity = EntityType.loadEntityRecursive(tag, respawn.level(), e -> e);
            if (entity != null) {
                entity.setUUID(entry.getKey());
                if (respawn.level().addFreshEntity(entity)) {
                    ReturnCapsuleMod.LOGGER.debug("[conversion] restored {} (uuid {})",
                            entity.getType(), entry.getKey());
                    restored.add(entry.getKey());
                    continue;
                }
                runBypassed(entity::discard);
            }
            if (levelNow > respawn.expires()) {
                restored.add(entry.getKey());
            }
        }
        restored.forEach(RESPAWNS::remove);

        List<UUID> discard = new ArrayList<>(PENDING.keySet());
        for (UUID id : discard) {
            Pending pending = PENDING.remove(id);
            if (pending == null) {
                continue;
            }
            Entity entity = pending.level().getEntity(id);
            if (entity != null && pending.level().getGameTime() >= pending.tick()) {
                runBypassed(entity::discard);
            }
        }
        purgeConversionEffects(event.getServer());
    }

    private static void purgeConversionEffects(net.minecraft.server.MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) {
            return;
        }
        for (ServerLevel level : server.getAllLevels()) {
            for (net.minecraft.server.level.ServerPlayer player : level.players()) {
                if (player.isSpectator() || !AnchorField.held(player)) {
                    continue;
                }
                for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, AnchorField.area(player))) {
                    if (!(entity instanceof Mob) || entity.getActiveEffects().isEmpty()) {
                        continue;
                    }
                    for (MobEffectInstance instance : new ArrayList<>(entity.getActiveEffects())) {
                        if (instance.getEffect().getCategory()
                                != net.minecraft.world.effect.MobEffectCategory.HARMFUL) {
                            entity.removeEffect(instance.getEffect());
                        }
                    }
                }
            }
        }
    }

    private ConversionGuard() {
    }
}
