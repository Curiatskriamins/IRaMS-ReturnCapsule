package com.curiats.returncapsule.guard.position;
import com.curiats.returncapsule.guard.position.AnchorTeleportGuard;


import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.util.AnchorField;
import com.curiats.returncapsule.util.Pets;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AnchorTeleportGuard {
    private static final double MIN_JUMP = 2.0D;

    private static final double MIN_RESIDUAL = 3.0D;

    private static final long COMMAND_GRACE_TICKS = 5L;

    private record Track(ResourceKey<Level> dimension, Vec3 pos, Vec3 motion) {
    }

    private static final Map<UUID, Track> TRACKS = new ConcurrentHashMap<>();

    private static final Map<UUID, Track> VEHICLE_TRACKS = new ConcurrentHashMap<>();

    private static final Map<UUID, Long> COMMAND_GRACE = new ConcurrentHashMap<>();

    @SubscribeEvent
    public static void cleanupGrace(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START && !COMMAND_GRACE.isEmpty()) {
            long now = event.getServer().overworld().getGameTime();
            COMMAND_GRACE.entrySet().removeIf(entry -> entry.getValue() < now);
        }
    }

    @SubscribeEvent
    public static void onCommandTeleport(EntityTeleportEvent.TeleportCommand event) {
        exempt(event.getEntity());
    }

    @SubscribeEvent
    public static void onSpreadPlayers(EntityTeleportEvent.SpreadPlayersCommand event) {
        exempt(event.getEntity());
    }

    private static void exempt(Entity entity) {
        if (entity != null && entity.level() != null) {
            COMMAND_GRACE.put(entity.getUUID(), entity.level().getGameTime() + COMMAND_GRACE_TICKS);
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || entity instanceof Player || Pets.isPet(entity)) {
            return;
        }
        UUID id = entity.getUUID();
        if (entity.isDeadOrDying() || entity.isRemoved()) {
            TRACKS.remove(id);
            VEHICLE_TRACKS.remove(id);
            return;
        }
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        if (isExempt(id, level)) {
            TRACKS.remove(id);
            VEHICLE_TRACKS.remove(id);
            return;
        }
        if (!(entity instanceof Mob)) {
            TRACKS.remove(id);
            return;
        }
        if (playerDriven(entity)) {
            TRACKS.remove(id);
            return;
        }
        if (entity.isPassenger()) {
            Entity vehicle = entity.getVehicle();
            if (vehicle != null) {
                detectVehicle(level, vehicle);
            }
            TRACKS.remove(id);
            return;
        }
        Vec3 current = entity.position();
        boolean covered = covered(level, current);
        Track previous = TRACKS.get(id);
        if (previous != null && previous.dimension().equals(level.dimension())) {
            Vec3 displacement = current.subtract(previous.pos());
            double jump = displacement.length();
            if (jump > MIN_JUMP && (covered || covered(level, previous.pos()))) {
                boolean fastMover = previous.motion().length() >= jump * 0.5D;
                boolean knockback = entity.hurtTime > 0;
                double residual = displacement.subtract(previous.motion()).length();
                if (!fastMover && !knockback && residual > MIN_RESIDUAL) {
                    punish(entity);
                    TRACKS.remove(id);
                    return;
                }
            }
        }
        TRACKS.put(id, new Track(level.dimension(), current, entity.getDeltaMovement()));
    }

    private static void detectVehicle(ServerLevel level, Entity vehicle) {
        UUID id = vehicle.getUUID();
        if (isExempt(id, level) || playerDriven(vehicle) || !hasLivingPassenger(vehicle)) {
            VEHICLE_TRACKS.remove(id);
            return;
        }
        for (Entity passenger : vehicle.getPassengers()) {
            if (passenger instanceof LivingEntity living && living.hurtTime > 0) {
                VEHICLE_TRACKS.put(id, new Track(level.dimension(), vehicle.position(), vehicle.getDeltaMovement()));
                return;
            }
        }
        Vec3 current = vehicle.position();
        boolean covered = covered(level, current);
        Track previous = VEHICLE_TRACKS.get(id);
        if (previous != null && previous.dimension().equals(level.dimension())) {
            Vec3 displacement = current.subtract(previous.pos());
            double jump = displacement.length();
            if (jump > MIN_JUMP && (covered || covered(level, previous.pos()))) {
                double residual = displacement.subtract(previous.motion()).length();
                if (previous.motion().length() < jump * 0.5D && residual > MIN_RESIDUAL) {
                    punish(vehicle);
                    VEHICLE_TRACKS.remove(id);
                    return;
                }
            }
        }
        VEHICLE_TRACKS.put(id, new Track(level.dimension(), current, vehicle.getDeltaMovement()));
    }

    public static boolean shouldBlockTeleport(Entity entity, double targetX, double targetY, double targetZ) {
        if (entity instanceof Player || entity.level().isClientSide || entity.isRemoved() || playerDriven(entity)) {
            return false;
        }
        if (entity instanceof LivingEntity living && Pets.isPet(living)) {
            return false;
        }
        if (entity instanceof LivingEntity living && !(living instanceof Mob)) {
            return false;
        }
        if (!(entity instanceof LivingEntity) && !hasLivingPassenger(entity)) {
            return false;
        }
        if (isExempt(entity.getUUID(), entity.level())) {
            return false;
        }
        if (!(entity.level() instanceof ServerLevel level)) {
            return false;
        }
        Vec3 target = new Vec3(targetX, targetY, targetZ);
        return covered(level, entity.position()) || covered(level, target);
    }

    public static void punish(Entity entity) {
        kill(entity);
        for (Entity passenger : entity.getPassengers()) {
            if (passenger instanceof Player player) {
                player.stopRiding();
            } else {
                punish(passenger);
            }
        }
    }

    private static void kill(Entity entity) {
        if (!(entity instanceof LivingEntity living) || living instanceof Player || Pets.isPet(living)) {
            return;
        }
        living.setHealth(0.0F);
        if (!living.isRemoved()) {
            living.die(living.damageSources().generic());
        }
    }

    private static boolean hasLivingPassenger(Entity vehicle) {
        for (Entity passenger : vehicle.getPassengers()) {
            if (passenger instanceof LivingEntity) {
                return true;
            }
        }
        return false;
    }

    private static boolean playerDriven(Entity entity) {
        if (entity instanceof Player) {
            return true;
        }
        if (entity.getControllingPassenger() instanceof Player) {
            return true;
        }
        for (Entity passenger : entity.getPassengers()) {
            if (passenger instanceof Player) {
                return true;
            }
        }
        return false;
    }

    public static boolean isExempt(Entity entity) {
        return entity != null && entity.level() != null && isExempt(entity.getUUID(), entity.level());
    }

    private static boolean isExempt(UUID id, Level level) {
        Long until = COMMAND_GRACE.get(id);
        return until != null && level.getGameTime() <= until;
    }

    private static boolean covered(ServerLevel level, Vec3 position) {
        return AnchorField.covers(level, position);
    }

    @SubscribeEvent
    public static void cleanupVehicles(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || VEHICLE_TRACKS.isEmpty()) {
            return;
        }
        VEHICLE_TRACKS.entrySet().removeIf(entry -> {
            Track track = entry.getValue();
            ServerLevel level = event.getServer().getLevel(track.dimension());
            Entity vehicle = level == null ? null : level.getEntity(entry.getKey());
            return vehicle == null || vehicle.isRemoved() || !hasLivingPassenger(vehicle);
        });
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        forget(event.getEntity());
    }

    @SubscribeEvent
    public static void onLeaveLevel(EntityLeaveLevelEvent event) {
        forget(event.getEntity());
    }

    private static void forget(Entity entity) {
        if (entity == null) {
            return;
        }
        UUID id = entity.getUUID();
        if (id == null) {
            return;
        }
        TRACKS.remove(id);
        VEHICLE_TRACKS.remove(id);
        COMMAND_GRACE.remove(id);
    }

    private AnchorTeleportGuard() {
    }
}
