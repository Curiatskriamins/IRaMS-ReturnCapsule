package com.curiats.returncapsule.guard.damage;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.mixin.guard.LivingEntityLootAccessor;
import com.curiats.returncapsule.mixin.guard.PersistentEntitySectionManagerAccessor;
import com.curiats.returncapsule.mixin.guard.ServerLevelEntityManagerAccessor;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Some mobs cancel die() and even remove(). die() is worked around by resolving loot manually;
 * remove() is worked around with setRemoved(), which is final and cannot be overridden.
 *
 * A few mods also clear the removal flag from their tick loop, so a forced removal is kept
 * asserted for a short window.
 */
@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ForcedDeath {
    private static final int ASSERT_TICKS = 40;

    private static final Map<UUID, Assertion> ASSERTIONS = new ConcurrentHashMap<>();

    /** UUIDs that must not come back: force load, chunk reload or a mod re-adding them. */
    private static final Map<UUID, Integer> BANNED = new ConcurrentHashMap<>();

    private static final int BAN_TICKS = 24_000;

    private record Assertion(ServerLevel level, int untilTick) {
    }

    private ForcedDeath() {
    }

    public static boolean kill(LivingEntity target, DamageSource source, Player killer) {
        if (target.isRemoved()) {
            return true;
        }
        try {
            if (killer != null) {
                target.setLastHurtByPlayer(killer);
                target.setLastHurtByMob(killer);
            }
            if (target instanceof LivingEntityLootAccessor accessor) {
                try {
                    accessor.returncapsule$dropAllDeathLoot(source);
                } catch (Throwable throwable) {
                    }
                try {
                    accessor.returncapsule$dropExperience();
                } catch (Throwable ignored) {
                }
            }
            if (killer != null) {
                target.awardKillScore(killer, 0, source);
            }
            target.remove(Entity.RemovalReason.KILLED);
            if (!target.isRemoved()) {
                target.setRemoved(Entity.RemovalReason.KILLED);
            }
            if (!target.isRemoved()) {
                return false;
            }
            if (target.level() instanceof ServerLevel level) {
                dropFromSectionStorage(level, target);
                int now = level.getServer().getTickCount();
                ASSERTIONS.put(target.getUUID(), new Assertion(level, now + ASSERT_TICKS));
                BANNED.put(target.getUUID(), now + BAN_TICKS);
            }
            return true;
        } catch (Throwable throwable) {
            return false;
        }
    }

    /**
     * Mimics what a chunk unload does to the entity itself: the entity is detached from the
     * chunk's entity section, so it is neither saved nor restored when that chunk reloads,
     * while the chunk itself stays loaded.
     */
    @SuppressWarnings("unchecked")
    private static void dropFromSectionStorage(ServerLevel level, Entity target) {
        try {
            var manager = ((ServerLevelEntityManagerAccessor) level).returncapsule$entityManager();
            EntitySectionStorage<net.minecraft.world.entity.Entity> storage =
                    ((PersistentEntitySectionManagerAccessor) manager).returncapsule$sectionStorage();
            long sectionKey = SectionPos.asLong(target.getBlockX() >> 4,
                    target.getBlockY() >> 4, target.getBlockZ() >> 4);
            EntitySection<net.minecraft.world.entity.Entity> section = storage.getSection(sectionKey);
            if (section == null) {
                return;
            }
            section.remove(target);
            if (section.isEmpty()) {
                storage.remove(sectionKey);
            }
        } catch (Throwable throwable) {
            }
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || BANNED.isEmpty()) {
            return;
        }
        var entity = event.getEntity();
        Integer until = BANNED.get(entity.getUUID());
        if (until == null) {
            return;
        }
        if (event.getLevel() instanceof ServerLevel level
                && level.getServer().getTickCount() > until) {
            BANNED.remove(entity.getUUID());
            return;
        }
        entity.setRemoved(Entity.RemovalReason.KILLED);
        if (event.getLevel() instanceof ServerLevel level) {
            dropFromSectionStorage(level, entity);
        }
    }

    private static void sweepBanned(TickEvent.ServerTickEvent event, int now) {
        if (BANNED.isEmpty()) {
            return;
        }
        BANNED.entrySet().removeIf(entry -> now > entry.getValue());
        for (UUID id : BANNED.keySet()) {
            for (ServerLevel level : event.getServer().getAllLevels()) {
                var entity = level.getEntity(id);
                if (entity == null) {
                    continue;
                }
                entity.setRemoved(Entity.RemovalReason.KILLED);
                dropFromSectionStorage(level, entity);
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || (ASSERTIONS.isEmpty() && BANNED.isEmpty())) {
            return;
        }
        int now = event.getServer().getTickCount();
        if (now % 20 == 0) {
            sweepBanned(event, now);
        }
        ASSERTIONS.entrySet().removeIf(entry -> {
            Assertion assertion = entry.getValue();
            if (now > assertion.untilTick()) {
                return true;
            }
            Entity entity = assertion.level().getEntity(entry.getKey());
            if (entity == null) {
                return true;
            }
            if (!entity.isRemoved()) {
                entity.setRemoved(Entity.RemovalReason.KILLED);
            }
            return false;
        });
    }
}
