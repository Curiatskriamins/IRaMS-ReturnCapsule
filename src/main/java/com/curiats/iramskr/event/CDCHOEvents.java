package com.curiats.iramskr.event;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.guard.conversion.ConversionGuard;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CDCHOEvents {

    private static final int RETRY_TICKS = 10;

    private static final Map<UUID, Integer> PENDING = new ConcurrentHashMap<>();

    private static final Set<UUID> REPORTERS = ConcurrentHashMap.newKeySet();

    private static final Set<UUID> COUNTED = ConcurrentHashMap.newKeySet();

    private static volatile boolean diskPending;

    private static int cleared;

    public static void purge(MinecraftServer server, ServerPlayer reporter) {
        if (REPORTERS.isEmpty()) {
            COUNTED.clear();
            cleared = 0;
        }
        if (reporter != null) {
            REPORTERS.add(reporter.getUUID());
        }
        diskPending = true;
        for (UUID ignored : new ArrayList<>(PENDING.keySet())) {
            PENDING.remove(ignored);
        }
        List<Entity> targets = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (!(entity instanceof Player)) {
                    targets.add(entity);
                }
            }
        }
        for (UUID uuid : targets.stream().map(Entity::getUUID).toList()) {
            PENDING.put(uuid, RETRY_TICKS);
            if (COUNTED.add(uuid)) {
                cleared++;
            }
        }
        for (UUID uuid : new ArrayList<>(PENDING.keySet())) {
            Entity entity = find(server, uuid);
            if (entity == null) {
                PENDING.remove(uuid);
                continue;
            }
            remove(entity);
        }
    }

    private static Entity find(MinecraftServer server, UUID uuid) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(uuid);
            if (entity != null && !(entity instanceof Player)) {
                return entity;
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = event.getServer();
        if (diskPending) {
            diskPending = false;
            int removed = com.curiats.iramskr.util.CDCHODisk.purge(server);
            cleared += removed;
            IramskrMod.LOGGER.info(
                    "[cdcho] removed {} unloaded entities from entity regions", removed);
        }
        if (!PENDING.isEmpty() && server.getTickCount() % 2 == 0) {
            for (UUID uuid : new ArrayList<>(PENDING.keySet())) {
                Entity entity = find(server, uuid);
                if (entity != null && !entity.isRemoved()) {
                    remove(entity);
                }
                Integer left = PENDING.get(uuid);
                if (left == null || left <= 2 || entity == null || entity.isRemoved()) {
                    PENDING.remove(uuid);
                } else {
                    PENDING.put(uuid, left - 2);
                }
            }
        }
        reportIfComplete(server);
    }

    private static void reportIfComplete(MinecraftServer server) {
        if (diskPending || !PENDING.isEmpty() || REPORTERS.isEmpty()) {
            return;
        }
        Component message = Component.translatable("message.iramskr.cdcho.cleared", cleared);
        for (UUID uuid : new ArrayList<>(REPORTERS)) {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player != null) {
                player.displayClientMessage(message, true);
            }
        }
        REPORTERS.clear();
        COUNTED.clear();
        cleared = 0;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        diskPending = false;
        PENDING.clear();
        REPORTERS.clear();
        COUNTED.clear();
        cleared = 0;
    }

    private static void remove(Entity entity) {
        if (entity instanceof Player || entity.isRemoved()) {
            return;
        }
        if (entity.level().isClientSide) {
            return;
        }
        try {
            entity.stopRiding();
        } catch (Throwable ignored) {
        }
        // IForgeEntity#getParts() returns null for entities which are not multipart.
        Entity[] parts = entity.getParts();
        if (parts != null) {
            for (Entity part : parts) {
                if (part == null) {
                    continue;
                }
                try {
                    ConversionGuard.runBypassed(part::discard);
                } catch (Throwable ignored) {
                }
            }
        }
        for (Entity passenger : new ArrayList<>(entity.getPassengers())) {
            if (passenger instanceof Player player) {
                try {
                    player.stopRiding();
                } catch (Throwable ignored) {
                }
            } else {
                remove(passenger);
            }
        }
        for (int attempt = 0; attempt < 4 && !entity.isRemoved(); attempt++) {
            try {
                switch (attempt) {
                    case 0 -> ConversionGuard.runBypassed(entity::discard);
                    case 1 -> ConversionGuard.runBypassed(
                            () -> entity.remove(Entity.RemovalReason.KILLED));
                    case 2 -> ConversionGuard.runBypassed(
                            () -> entity.setRemoved(Entity.RemovalReason.DISCARDED));
                    default -> {
                        if (entity instanceof LivingEntity living) {
                            ConversionGuard.runBypassed(() -> {
                                living.setHealth(0.0F);
                                living.die(living.damageSources().genericKill());
                            });
                        }
                        ConversionGuard.runBypassed(entity::discard);
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        if (!entity.isRemoved()) {
            try {
                entity.setRemoved(Entity.RemovalReason.DISCARDED);
            } catch (Throwable ignored) {
            }
        }
    }

    private CDCHOEvents() {
    }
}
