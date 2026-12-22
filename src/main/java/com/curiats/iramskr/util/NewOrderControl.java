package com.curiats.iramskr.util;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.curiats.iramskr.registry.ModEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class NewOrderControl {
    private static final Map<UUID, Input> INPUTS = new ConcurrentHashMap<>();

    private static final Map<UUID, MoveState> MOVE_STATE = new ConcurrentHashMap<>();

    private record MoveState(double x, double y, double z, int idle) {
    }

    private static final int AIM_INTERVAL_TICKS = 5;

    private static final double AIM_RADIUS = 24.0D;

    private static final double AIM_COS = 0.965D;

    private record Input(float forward, float strafe, boolean jump, int tick) {
    }

    private NewOrderControl() {
    }

    public static boolean canControl(Player player, Mob mob) {
        return mob.hasEffect(ModEffects.ORDER_MARK.get());
    }

    public static boolean isControlling(Player player, Mob mob) {
        return player.getVehicle() == mob && canControl(player, mob);
    }

    public static void mount(ServerPlayer player, Mob mob) {
        if (!canControl(player, mob)) {
            return;
        }
        mob.setPersistenceRequired();
        INPUTS.put(player.getUUID(), new Input(0.0F, 0.0F, false, mob.tickCount));
        player.startRiding(mob, true);
    }

    public static void dismount(ServerPlayer player, Mob mob) {
        INPUTS.remove(player.getUUID());
        player.stopRiding();
    }

    public static void release(ServerPlayer player) {
        if (player.getVehicle() instanceof Mob mob) {
            dismount(player, mob);
        }
    }

    public static void onInput(ServerPlayer player, int entityId, float forward, float strafe, boolean jump) {
        if (!(player.getVehicle() instanceof Mob mob) || mob.getId() != entityId) {
            return;
        }
        if (!canControl(player, mob)) {
            return;
        }
        INPUTS.put(player.getUUID(), new Input(
                clamp(forward), clamp(strafe), jump, mob.tickCount));
    }

    private static ServerPlayer riderOf(Mob mob) {
        return mob.getFirstPassenger() instanceof ServerPlayer rider && canControl(rider, mob) ? rider : null;
    }


    public static void drive(Mob mob) {
        ServerPlayer rider = riderOf(mob);
        if (rider == null) {
            return;
        }
        mob.getNavigation().stop();
        mob.setTarget(aimTarget(rider, mob));
        NewOrderStorage.guardBrainTarget(mob);

        Input input = INPUTS.get(rider.getUUID());
        if (input == null || mob.tickCount - input.tick() > 5) {
            input = new Input(0.0F, 0.0F, false, mob.tickCount);
        }

        mob.setYRot(rider.getYRot());
        mob.setYHeadRot(rider.getYRot());
        mob.setXRot(rider.getXRot() * 0.5F);

        double forward = input.forward();
        double strafe = input.strafe();
        double yaw = Math.toRadians(rider.getYRot());
        double dx = -Math.sin(yaw) * forward + Math.cos(yaw) * strafe;
        double dz = Math.cos(yaw) * forward + Math.sin(yaw) * strafe;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length > 1.0E-4D) {
            dx /= length;
            dz /= length;
        }
        boolean idle = Math.abs(forward) < 0.01D && Math.abs(strafe) < 0.01D;
        boolean swimming = mob.isInWaterOrBubble();
        boolean flying = canFly(mob);
        boolean airborne = !mob.onGround() || mob.isNoGravity() || swimming;

        if (idle) {
            mob.getMoveControl().setWantedPosition(mob.getX(), mob.getY(), mob.getZ(), 0.0D);
            if (airborne && (flying || swimming)) {
                mob.setDeltaMovement(mob.getDeltaMovement().scale(0.55D));
                mob.hasImpulse = true;
            }
            return;
        }
        if (airborne) {
            if (!flying && !swimming) {
                double speed = Math.max(0.14D, mob.getAttributeValue(Attributes.MOVEMENT_SPEED) * 2.2D);
                mob.setDeltaMovement(dx * speed, mob.getDeltaMovement().y, dz * speed);
                mob.hasImpulse = true;
                return;
            }
            double speed = Math.max(0.14D, mob.getAttributeValue(Attributes.MOVEMENT_SPEED) * 2.2D);
            double lift = -Math.sin(Math.toRadians(rider.getXRot()));
            double vy = input.jump() ? 0.20D : lift * speed;
            mob.setDeltaMovement(dx * speed, vy, dz * speed);
            mob.hasImpulse = true;
            mob.fallDistance = 0.0F;
            return;
        }
        double speed = Math.max(0.6D, mob.getAttributeValue(Attributes.MOVEMENT_SPEED) * 8.0D);
        mob.getMoveControl().setWantedPosition(mob.getX() + dx * 3.0D, mob.getY(), mob.getZ() + dz * 3.0D, speed);

        MoveState state = MOVE_STATE.get(mob.getUUID());
        boolean moved = state == null
                || mob.distanceToSqr(state.x, mob.getY(), state.z) > 4.0E-4D;
        int idleTicks = moved || state == null ? 0 : state.idle() + 1;
        MOVE_STATE.put(mob.getUUID(), new MoveState(mob.getX(), mob.getY(), mob.getZ(), idleTicks));
        if (idleTicks > 8) {
            double push = Math.max(0.08D, mob.getAttributeValue(Attributes.MOVEMENT_SPEED) * 1.6D);
            mob.setDeltaMovement(mob.getDeltaMovement().x + dx * push,
                    mob.getDeltaMovement().y,
                    mob.getDeltaMovement().z + dz * push);
            mob.hasImpulse = true;
        }
        if (input.jump() && mob.onGround()) {
            mob.getJumpControl().jump();
        }
    }

    private static boolean canFly(Mob mob) {
        return mob instanceof FlyingMob
                || mob instanceof FlyingAnimal
                || mob instanceof Vex
                || mob instanceof Bat
                || mob instanceof Allay
                || mob instanceof WitherBoss
                || mob instanceof EnderDragon
                || mob.isNoGravity();
    }

    private static LivingEntity aimTarget(ServerPlayer rider, Mob mob) {
        if (!(rider.level() instanceof ServerLevel level)) {
            return null;
        }
        Vec3 eye = rider.getEyePosition();
        Vec3 look = rider.getViewVector(1.0F).normalize();
        LivingEntity best = null;
        double bestDot = AIM_COS;
        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class,
                rider.getBoundingBox().inflate(AIM_RADIUS))) {
            if (candidate == rider || candidate == mob || candidate instanceof Player
                    || NewOrderStorage.isSummon(candidate)
                    || Pets.isPet(candidate)) {
                continue;
            }
            Vec3 relative = candidate.getEyePosition().subtract(eye);
            if (relative.lengthSqr() < 1.0E-4D) {
                continue;
            }
            double dot = relative.normalize().dot(look);
            if (dot > bestDot) {
                bestDot = dot;
                best = candidate;
            }
        }
        return best;
    }

    private static float clamp(float value) {
        return Math.max(-1.0F, Math.min(1.0F, value));
    }
}
