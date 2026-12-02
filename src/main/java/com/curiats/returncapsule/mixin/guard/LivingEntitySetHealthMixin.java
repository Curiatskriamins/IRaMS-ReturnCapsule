package com.curiats.returncapsule.mixin.guard;

import com.curiats.returncapsule.Config;
import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.compat.PlayerEquipment;
import com.curiats.returncapsule.entity.MannedCapsuleEntity;
import com.curiats.returncapsule.entity.humanoid.NeutralHumanoid;
import com.curiats.returncapsule.guard.damage.PlayerEquipmentDamage;
import com.curiats.returncapsule.guard.health.HealthProtection;
import com.curiats.returncapsule.guard.position.ForcedDisplacementGuard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.atomic.AtomicLong;

@Mixin(LivingEntity.class)
public abstract class LivingEntitySetHealthMixin {

    private static final AtomicLong WRITES = new AtomicLong();
    private static final ThreadLocal<Boolean> CONVERTING = ThreadLocal.withInitial(() -> false);

    @Inject(method = "setHealth", at = @At("HEAD"), cancellable = true, require = 0)
    private void returncapsule$guardSetHealth(float health, CallbackInfo ci) {
        Object self = this;
        if (self instanceof ServerPlayer player) {
            if (player.level().isClientSide) {
                return;
            }
            if (player.getVehicle() instanceof MannedCapsuleEntity) {
                HealthProtection.cancelExpected(player);
                ci.cancel();
                return;
            }
            convertPlayer(player, health, ci);
            return;
        }
        if (self instanceof NeutralHumanoid humanoid) {
            convertHumanoid(humanoid, health, ci);
            return;
        }
        if (self instanceof LivingEntity living) {
            convertWearer(living, health, ci);
        }
    }

    private static void convertPlayer(ServerPlayer player, float health, CallbackInfo ci) {
        float loss = player.getHealth() - health;
        if (loss <= 0.0F) {
            return;
        }
        if (PlayerEquipment.isPaying(player)) {
            HealthProtection.cancelExpected(player);
            return;
        }
        Float locked = com.curiats.returncapsule.event.DailyLastStand.lockedHealth(player);
        if (locked != null) {
            HealthProtection.cancelExpected(player);
            if (Math.abs(health - locked) > 0.001F) {
                ci.cancel();
            }
            return;
        }
        if (PlayerEquipment.insideHurt(player) && HealthProtection.isExpectedWrite(player, health)) {
            return;
        }
        if (com.curiats.returncapsule.event.StandardLock.isLockdownActive(player) && health < player.getHealth()) {
            HealthProtection.cancelExpected(player);
            ci.cancel();
            return;
        }
        if (player.isDeadOrDying()) {
            return;
        }
        boolean setWorn = Config.EQUIPMENT_SET_ENABLED.get() && PlayerEquipment.wearingFullSet(player);
        if (Config.ANCHOR_GUARD_DEBUG.get() && WRITES.incrementAndGet() <= 60) {
            ReturnCapsuleMod.LOGGER.info("[equipment] direct write loss={} insideHurt={} set={} health={}",
                    loss, PlayerEquipment.insideHurt(player), setWorn, player.getHealth());
        }
        if (!setWorn) {
            return;
        }
        ci.cancel();
        ForcedDisplacementGuard.reflectDirect(player, loss);
        if (health <= 0.0F) {
            PlayerEquipment.convert(player, player.getHealth());
            return;
        }
        PlayerEquipment.convert(player, loss);
    }

    private static void convertWearer(LivingEntity living, float health, CallbackInfo ci) {
        if (living.level().isClientSide || CONVERTING.get() || living.hurtTime > 0 || living.isDeadOrDying()) {
            return;
        }
        float loss = living.getHealth() - health;
        if (loss <= 0.0F) {
            return;
        }
        if (!Config.EQUIPMENT_SET_ENABLED.get() || !PlayerEquipment.wearingFullSet(living)) {
            return;
        }
        ci.cancel();
        ForcedDisplacementGuard.reflectDirect(living, loss);
        CONVERTING.set(true);
        try {
            LivingEntity attacker = living.getLastHurtByMob();
            float amount = health <= 0.0F ? living.getHealth() : loss;
            living.hurt(attacker == null
                    ? living.damageSources().generic()
                    : living.damageSources().mobAttack(attacker), amount);
        } finally {
            CONVERTING.set(false);
        }
    }

    private static void convertHumanoid(NeutralHumanoid humanoid, float health, CallbackInfo ci) {
        if (humanoid.level().isClientSide || humanoid.isApplyingHit() || humanoid.bypassesProtections()) {
            return;
        }
        float loss = humanoid.getHealth() - health;
        if (loss <= 0.0F) {
            return;
        }
        if (health <= 0.0F) {
            ci.cancel();
            humanoid.dieFromDirectHealthWrite(humanoid.damageSources().mobAttack(humanoid.recentAttacker()));
            return;
        }
        ci.cancel();
        humanoid.setConvertedHit(true);
        try {
            humanoid.hurt(humanoid.damageSources().mobAttack(humanoid.recentAttacker()), loss);
        } finally {
            humanoid.setConvertedHit(false);
        }
    }
}
