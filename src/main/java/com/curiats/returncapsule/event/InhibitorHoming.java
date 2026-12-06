package com.curiats.returncapsule.event;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.util.Pets;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class InhibitorHoming {
    private static final String TAG_TARGET = "returncapsule_homing_target";

    private static final double RANGE = 24.0D;

    @SubscribeEvent
    public static void onArrowJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || event.getLevel().isClientSide()
                || !(event.getEntity() instanceof AbstractArrow arrow)) {
            return;
        }
        if (arrow.tickCount > 1 || arrow.getPersistentData().hasUUID(TAG_TARGET)) {
            return;
        }
        Entity owner = arrow.getOwner();
        if (!(owner instanceof ServerPlayer player) || !player.isShiftKeyDown()
                || !InhibitorRemains.isActive(player)) {
            return;
        }
        if (!(player.getMainHandItem().is(Items.BOW) || player.getOffhandItem().is(Items.BOW)
                || player.getMainHandItem().is(Items.CROSSBOW) || player.getOffhandItem().is(Items.CROSSBOW))) {
            return;
        }
        LivingEntity target = findTarget(player);
        if (target != null) {
            arrow.getPersistentData().putUUID(TAG_TARGET, target.getUUID());
        }
    }

    private static LivingEntity findTarget(ServerPlayer player) {
        AABB box = player.getBoundingBox().inflate(RANGE);
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity candidate : player.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (candidate == player || candidate.isDeadOrDying() || !(candidate instanceof Enemy)
                    || Pets.isPet(candidate)
                    || !player.hasLineOfSight(candidate)) {
                continue;
            }
            double distance = candidate.distanceToSqr(player);
            if (distance <= RANGE * RANGE && distance < bestDistance) {
                best = candidate;
                bestDistance = distance;
            }
        }
        return best;
    }

    public static void tickArrow(AbstractArrow arrow) {
        if (arrow.isRemoved()) {
            return;
        }
        CompoundTag data = arrow.getPersistentData();
        if (!data.hasUUID(TAG_TARGET) || arrow.level().isClientSide) {
            return;
        }
        if (!(arrow.level() instanceof ServerLevel level)) {
            return;
        }
        Entity entity = level.getEntity(data.getUUID(TAG_TARGET));
        if (!(entity instanceof LivingEntity target) || !target.isAlive() || target.isRemoved()) {
            data.remove(TAG_TARGET);
            return;
        }
        Vec3 current = arrow.getDeltaMovement();
        Vec3 toTarget = target.getBoundingBox().getCenter().subtract(arrow.position());
        double distance = toTarget.length();
        if (distance < 0.5D) {
            return;
        }
        double speed = Math.max(1.2D, current.length());
        Vec3 desired = toTarget.normalize().scale(speed);

        Vec3 blended = current.scale(0.75D).add(desired.scale(0.25D));

        blended = blended.add(0.0D, 0.05D, 0.0D);
        arrow.setDeltaMovement(blended);
        arrow.hasImpulse = true;
    }

    private InhibitorHoming() {
    }
}
