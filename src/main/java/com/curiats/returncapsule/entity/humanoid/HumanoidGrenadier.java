package com.curiats.returncapsule.entity.humanoid;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.curiats.returncapsule.compat.lrt.Throwables;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class HumanoidGrenadier {
    private static final int COOLDOWN_TICKS = 30 * 20;

    private static final int CALM_THRESHOLD = 40;
    private static final double MIN_RANGE = 5.0D;
    private static final double MAX_RANGE = 22.0D;

    private static final double PLAYER_SEARCH_RADIUS = 32.0D;

    private static final double STEP_SIDE_OFFSET = 3.5D;

    private static final double SAFE_RADIUS_PADDING = 2.5D;

    private static final double SAFE_AREA_PADDING = 12.0D;

    private static final double TICKS_PER_SECOND = 20.0D;

    private static final double JUMP_RISE_FRACTION = 0.7D;

    private static final double HORIZONTAL_DAMPING = 0.99D;
    private static final Map<Integer, Integer> COOLDOWN = new ConcurrentHashMap<>();

    private static final Map<Integer, Vec3> PENDING = new ConcurrentHashMap<>();

    private static final Map<Integer, ItemStack> CHOSEN = new ConcurrentHashMap<>();

    private static final Map<Integer, Integer> CHOSEN_TARGET = new ConcurrentHashMap<>();

    private static final Map<Integer, Double> JUMP_START = new ConcurrentHashMap<>();

    private static final double JUMP_APEX = 1.25D;

    private HumanoidGrenadier() {
    }

    public static boolean tryThrow(NeutralHumanoid humanoid, LivingEntity target, boolean sightBlocked) {
        if (humanoid.level().isClientSide || humanoid.isPassenger() || humanoid.isDowned()) {
            return false;
        }
        if (!HumanoidToggles.isEnabled(HumanoidToggles.Slot.RANGED)) {
            return false;
        }
        int cooldown = COOLDOWN.getOrDefault(humanoid.getId(), 0);
        if (cooldown > 0) {
            COOLDOWN.put(humanoid.getId(), cooldown - 1);
            return false;
        }
        double distance = humanoid.distanceTo(target);
        if (distance < MIN_RANGE || distance > MAX_RANGE) {
            return false;
        }
        ItemStack stack = chosen(humanoid, target);
        if (stack.isEmpty()) {
            return false;
        }
        Throwables.ThrowableInfo info = Throwables.describe(stack);
        if (info == null) {
            return false;
        }
        Vec3 pending = PENDING.get(humanoid.getId());
        if (pending != null) {
            double start = JUMP_START.getOrDefault(humanoid.getId(), humanoid.getY());
            if (humanoid.onGround()) {
                PENDING.remove(humanoid.getId());
                return false;
            }
            if (humanoid.getY() - start < JUMP_APEX * JUMP_RISE_FRACTION) {
                return false;
            }
            PENDING.remove(humanoid.getId());
            return release(humanoid, stack, pending, info);
        }
        Vec3 impact = pickImpact(humanoid, target, info, humanoid.getEyePosition());
        if (impact != null) {
            return release(humanoid, stack, impact, info);
        }
        Vec3 apex = humanoid.getEyePosition().add(0.0D, JUMP_APEX, 0.0D);
        impact = pickImpact(humanoid, target, info, apex);
        if (impact == null) {
            stepAside(humanoid, target);
            return false;
        }
        PENDING.put(humanoid.getId(), impact);
        JUMP_START.put(humanoid.getId(), humanoid.getY());
        humanoid.setDeltaMovement(0.0D, 0.42D, 0.0D);
        humanoid.hasImpulse = true;
        return false;
    }

    public static boolean throwAtPoint(NeutralHumanoid humanoid, Vec3 point) {
        if (humanoid.level().isClientSide || humanoid.isPassenger() || humanoid.isDowned()) {
            return false;
        }
        if (!HumanoidToggles.isEnabled(HumanoidToggles.Slot.RANGED)) {
            return false;
        }
        ItemStack stack = randomGrenade(humanoid);
        if (stack.isEmpty()) {
            return false;
        }
        Throwables.ThrowableInfo info = Throwables.describe(stack);
        if (info == null) {
            return false;
        }
        float[] angles = solveAngles(humanoid.getEyePosition(), point, info);
        if (angles == null) {
            return false;
        }
        return Throwables.throwAt(humanoid.level(), humanoid, stack, angles[0], angles[1]);
    }

    private static boolean release(NeutralHumanoid humanoid, ItemStack stack, Vec3 impact,
            Throwables.ThrowableInfo info) {        float[] angles = solveAngles(humanoid.getEyePosition(), impact, info);
        if (angles == null) {
            return false;
        }
        if (!Throwables.throwAt(humanoid.level(), humanoid, stack, angles[0], angles[1])) {
            return false;
        }
        CHOSEN.remove(humanoid.getId());
        CHOSEN_TARGET.remove(humanoid.getId());
        COOLDOWN.put(humanoid.getId(), COOLDOWN_TICKS);
        return true;
    }

    private static Vec3 pickImpact(NeutralHumanoid humanoid, LivingEntity target,
            Throwables.ThrowableInfo info, Vec3 origin) {
        double spread = Math.max(1.0D, info.radius() * 0.55D);
        Vec3 base = impactPoint(humanoid, target, info);
        Vec3[] candidates = new Vec3[]{
                base,
                base.add(spread, 0.0D, 0.0D),
                base.add(-spread, 0.0D, 0.0D),
                base.add(0.0D, 0.0D, spread),
                base.add(0.0D, 0.0D, -spread),
                base.add(spread, 0.0D, spread),
                base.add(-spread, 0.0D, -spread)
        };
        Vec3 best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (Vec3 candidate : candidates) {
            if (solveAngles(origin, candidate, info) == null) {
                continue;
            }
            if (!safeBlast(humanoid, candidate, info)) {
                continue;
            }
            double score = -candidate.distanceTo(target.position());
            if (score > bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        return best;
    }

    private static void stepAside(NeutralHumanoid humanoid, LivingEntity target) {
        double dx = target.getX() - humanoid.getX();
        double dz = target.getZ() - humanoid.getZ();
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1.0E-3D) {
            return;
        }
        double px = -dz / length;
        double pz = dx / length;
        double sign = 1.0D;
        Player player = humanoid.level().getNearestPlayer(humanoid, PLAYER_SEARCH_RADIUS);
        if (player != null) {
            double dotPlayer = (player.getX() - humanoid.getX()) * px + (player.getZ() - humanoid.getZ()) * pz;
            sign = dotPlayer > 0.0D ? -1.0D : 1.0D;
        }
        double stepX = humanoid.getX() + px * sign * STEP_SIDE_OFFSET;
        double stepZ = humanoid.getZ() + pz * sign * STEP_SIDE_OFFSET;
        BlockPos spot = BlockPos.containing(stepX, humanoid.getY(), stepZ);
        if (HumanoidTraversal.canStandOn(humanoid.level(), spot)) {
            humanoid.requestMove(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, 1.3D, 2);
        }
    }

    private static boolean safeBlast(NeutralHumanoid humanoid, Vec3 impact,
            Throwables.ThrowableInfo info) {
        double radius = info.radius() + SAFE_RADIUS_PADDING;
        if (humanoid.position().distanceTo(impact) < radius) {
            return false;
        }
        for (Player player : humanoid.level().getEntitiesOfClass(
                Player.class,
                humanoid.getBoundingBox().inflate(radius + SAFE_AREA_PADDING))) {
            if (player.position().distanceTo(impact) < radius) {
                return false;
            }
        }
        for (NeutralHumanoid other : humanoid.level().getEntitiesOfClass(NeutralHumanoid.class,
                humanoid.getBoundingBox().inflate(radius + SAFE_AREA_PADDING))) {
            if (other != humanoid && other.position().distanceTo(impact) < radius) {
                return false;
            }
        }
        return true;
    }

    private static Vec3 impactPoint(NeutralHumanoid humanoid, LivingEntity target, Throwables.ThrowableInfo info) {
        double seconds = info.contact() ? 0.0D : info.lifeTime() / 20.0D;
        Vec3 predicted = target.position().add(target.getDeltaMovement().scale(seconds * TICKS_PER_SECOND));
        if (info.contact()) {
            predicted = predicted.add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        } else {
            predicted = predicted.add(0.0D, 0.15D, 0.0D);
        }
        return predicted;
    }

    private static float[] solveAngles(Vec3 from, Vec3 to, Throwables.ThrowableInfo info) {
        Vec3 flat = new Vec3(to.x - from.x, 0.0D, to.z - from.z);
        double distance = flat.length();
        if (distance < 1.0E-3D) {
            return null;
        }
        float yaw = (float) Math.toDegrees(Math.atan2(-flat.x, flat.z));
        double height = to.y - from.y;
        float bestPitch = Float.NaN;
        double bestError = Double.MAX_VALUE;
        for (int pitch = -75; pitch <= 70; pitch += 1) {
            double vx = Math.cos(Math.toRadians(pitch)) * info.initialSpeed();
            double vy = Math.sin(Math.toRadians(pitch)) * info.initialSpeed();
            double px = 0.0D;
            double py = 0.0D;
            boolean crossed = false;
            for (int tick = 0; tick < 140; tick++) {
                px += vx;
                py += vy;
                vx *= HORIZONTAL_DAMPING;
                vy = vy * 0.99D - info.gravity();
                if (py <= height && vy < 0.0D) {
                    crossed = true;
                    break;
                }
            }
            if (!crossed) {
                continue;
            }
            double error = Math.abs(px - distance);
            if (error < bestError) {
                bestError = error;
                bestPitch = pitch;
            }
        }
        if (Float.isNaN(bestPitch) || bestError > 3.0D) {
            return null;
        }
        return new float[]{bestPitch, yaw};
    }

    private static ItemStack chosen(NeutralHumanoid humanoid, LivingEntity target) {
        ItemStack stack = CHOSEN.get(humanoid.getId());
        Integer targetId = CHOSEN_TARGET.get(humanoid.getId());
        if (stack != null && !stack.isEmpty() && targetId != null && targetId == target.getId()) {
            return stack;
        }
        stack = chooseGrenade(humanoid, target);
        if (!stack.isEmpty()) {
            CHOSEN.put(humanoid.getId(), stack);
            CHOSEN_TARGET.put(humanoid.getId(), target.getId());
        }
        return stack;
    }

    private static ItemStack chooseGrenade(NeutralHumanoid humanoid, LivingEntity target) {
        List<ItemStack> pool = Throwables.available();
        List<ItemStack> usable = new ArrayList<>();
        ItemStack molotov = ItemStack.EMPTY;
        boolean slow = target.getDeltaMovement().horizontalDistance() <= 0.15D;
        for (ItemStack candidate : pool) {
            Throwables.ThrowableInfo info = Throwables.describe(candidate);
            if (info == null || !usable(info)) {
                continue;
            }
            usable.add(candidate);
            String path = info.id().getPath().toLowerCase(Locale.ROOT);
            if (molotov.isEmpty() && (path.contains("molotov") || path.contains("incendiary")
                    || path.contains("fire"))) {
                molotov = candidate;
            }
        }
        if (usable.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (slow && !molotov.isEmpty()) {
            return molotov;
        }
        return usable.get(humanoid.getRandom().nextInt(usable.size())).copy();
    }

    public static ItemStack randomGrenade(NeutralHumanoid humanoid) {
        List<ItemStack> usable = new ArrayList<>();
        for (ItemStack candidate : Throwables.available()) {
            Throwables.ThrowableInfo info = Throwables.describe(candidate);
            if (info != null && usable(info)) {
                usable.add(candidate);
            }
        }
        if (usable.isEmpty()) {
            return ItemStack.EMPTY;
        }
        return usable.get(humanoid.getRandom().nextInt(usable.size())).copy();
    }

    private static boolean usable(Throwables.ThrowableInfo info) {
        String path = info.id().getPath().toLowerCase(Locale.ROOT);
        if (path.contains("smoke") || path.contains("flash") || path.contains("stun")
                || path.contains("tear") || path.contains("gas")) {
            return false;
        }
        if (info.cloud() && !(path.contains("molotov") || path.contains("incendiary")
                || path.contains("fire"))) {
            return false;
        }
        if (info.destroysBlocks() || info.remote()) {
            return false;
        }
        return info.explosive() && info.damage() > 0.0D;
    }
}
