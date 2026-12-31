package com.curiats.iramskr.mixin.guard;

import java.util.concurrent.atomic.AtomicLong;

import com.curiats.iramskr.Config;
import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.compat.PlayerEquipment;
import com.curiats.iramskr.compat.vehicle.VehicleAbnormalDamageGuard;
import com.curiats.iramskr.entity.MannedCapsuleEntity;
import com.curiats.iramskr.entity.humanoid.NeutralHumanoid;
import com.curiats.iramskr.event.DailyLastStand;
import com.curiats.iramskr.event.DownedState;
import com.curiats.iramskr.event.CounterattackDeterminationEvents;
import com.curiats.iramskr.event.StandardLock;
import com.curiats.iramskr.guard.anchor.AnchorGuardHealth;
import com.curiats.iramskr.guard.damage.PlayerEquipmentDamage;
import com.curiats.iramskr.guard.health.HealthProtection;
import com.curiats.iramskr.guard.health.DirectHealthWriteGuard;
import com.curiats.iramskr.guard.context.ServerHurtContext;
import com.curiats.iramskr.guard.position.ForcedDisplacementGuard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntitySetHealthMixin {

    private static final AtomicLong WRITES = new AtomicLong();
    private static final ThreadLocal<Boolean> CONVERTING = ThreadLocal.withInitial(() -> false);

    @Inject(method = "setHealth", at = @At("HEAD"), cancellable = true, require = 0)
    private void iramskr$guardSetHealth(float health, CallbackInfo ci) {
        Object self = this;
        if (self instanceof ServerPlayer player) {
            if (player.level().isClientSide) {
                return;
            }
            if (DownedState.isDowned(player)) {
                HealthProtection.cancelExpected(player);
                ci.cancel();
                return;
            }
            if (!ServerHurtContext.inside() && !PlayerEquipment.isPaying(player)
                    && !DirectHealthWriteGuard.isAllowed() && !AnchorGuardHealth.isApplying()
                    && VehicleAbnormalDamageGuard.isYwzjVehicle(player.getVehicle())
                    && health < player.getHealth() - 0.0001F) {
                VehicleAbnormalDamageGuard.onDirectHealthLoss(player);
                HealthProtection.cancelExpected(player);
                ci.cancel();
                return;
            }
            if (health < player.getHealth() - 0.0001F
                    && !ServerHurtContext.inside()
                    && !PlayerEquipment.isPaying(player)
                    && !DirectHealthWriteGuard.isAllowed()
                    && !AnchorGuardHealth.isApplying()
                    && CounterattackDeterminationEvents.absorbDirect(player, player.getHealth() - health)) {
                HealthProtection.cancelExpected(player);
                ci.cancel();
                return;
            }
            AnchorGuardHealth.ensureState(player);
            if (AnchorGuardHealth.enabled(player)) {
                HealthProtection.cancelExpected(player);
                ci.cancel();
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
        Float locked = DailyLastStand.lockedHealth(player);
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
        if (StandardLock.isLockdownActive(player) && health < player.getHealth()) {
            HealthProtection.cancelExpected(player);
            ci.cancel();
            return;
        }
        if (player.isDeadOrDying()) {
            return;
        }
        boolean setWorn = Config.EQUIPMENT_SET_ENABLED.get() && PlayerEquipment.wearingFullSet(player);
        if (Config.ANCHOR_GUARD_DEBUG.get() && WRITES.incrementAndGet() <= 60) {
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
