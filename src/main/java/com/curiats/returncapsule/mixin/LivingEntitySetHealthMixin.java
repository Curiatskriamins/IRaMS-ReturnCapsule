package com.curiats.returncapsule.mixin;

import com.curiats.returncapsule.Config;
import com.curiats.returncapsule.compat.PlayerEquipment;
import com.curiats.returncapsule.entity.MannedCapsuleEntity;
import com.curiats.returncapsule.entity.humanoid.NeutralHumanoid;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntitySetHealthMixin {
    private static final java.util.concurrent.atomic.AtomicLong TEMP_WRITE_LOG =
            new java.util.concurrent.atomic.AtomicLong();
    @Inject(method = "setHealth", at = @At("HEAD"), cancellable = true)
    private void returncapsule$cancelPassengerSetHealth(float health, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer player
                && player.getVehicle() instanceof MannedCapsuleEntity) {
            ci.cancel();
        }
    }

    @Inject(method = "setHealth", at = @At("HEAD"), cancellable = true, require = 0)
    private void returncapsule$convertPlayerHealthLoss(float health, CallbackInfo ci) {
        if (!((Object) this instanceof ServerPlayer player) || player.level().isClientSide) {
            return;
        }
        // Direction first: LivingEntity's constructor raises health to the max before Player has an inventory, so a
        // heal check must not touch equipment at all.
        float loss = player.getHealth() - health;
        if (loss <= 0.0F) {
            return;
        }
        // Deliberate payments (blade support heal) are not damage and must not be converted.
        if (PlayerEquipment.isPaying(player)) {
            return;
        }
        // Daily last stand: health is locked, so no write other than the locked value may land.
        Float locked = com.curiats.returncapsule.event.DailyLastStand.lockedHealth(player);
        if (locked != null) {
            if (Math.abs(health - locked) > 0.001F) {
                ci.cancel();
            }
            return;
        }
        // Inside a hurt call only vanilla's own final write is allowed through (already mitigated by the ladder).
        // A mod writing health inside the same hurt call is still a bypass and must be converted.
        // This has to run before the lockdown so /kill and the void can still land their vanilla writes.
        if (PlayerEquipment.insideHurt(player)) {
            if (com.curiats.returncapsule.event.PlayerEquipmentDamage.isExpectedHurtWrite(player, health)) {
                return;
            }
        }
        // Accounting gap lockdown: health cannot be lowered by anything else until it expires.
        if (com.curiats.returncapsule.event.StandardLock.isLockdownActive(player)
                && health < player.getHealth()) {
            ci.cancel();
            return;
        }
        if (player.isDeadOrDying()) {
            return;
        }
        boolean setWorn = Config.EQUIPMENT_SET_ENABLED.get() && PlayerEquipment.wearingFullSet(player);
        if (Config.ANCHOR_GUARD_DEBUG.get() && TEMP_WRITE_LOG.incrementAndGet() <= 60) {
            com.curiats.returncapsule.ReturnCapsuleMod.LOGGER.info("[equipment] direct write loss={} insideHurt={} set={} health={}",
                    loss, PlayerEquipment.insideHurt(player), setWorn, player.getHealth());
        }
        if (!setWorn) {
            return;
        }
        ci.cancel();
        com.curiats.returncapsule.event.ForcedDisplacementGuard.reflectDirect(player, loss);
        if (health <= 0.0F) {
            PlayerEquipment.convert(player, player.getHealth());
            return;
        }
        PlayerEquipment.convert(player, loss);
    }

    private static final ThreadLocal<Boolean> CONVERTING = ThreadLocal.withInitial(() -> false);

    /**
     * Pets and other wearers: a direct health write from a parasite skips armour and the hurt path just like it does
     * for players, so replay it through hurt. Vanilla damage inside hurt is excluded with hurtTime and a re-entry flag.
     */
    @Inject(method = "setHealth", at = @At("HEAD"), cancellable = true, require = 0)
    private void returncapsule$convertWearerHealthLoss(float health, CallbackInfo ci) {
        if (!((Object) this instanceof LivingEntity living)
                || living instanceof ServerPlayer
                || living instanceof NeutralHumanoid
                || living.level().isClientSide) {
            return;
        }
        if (CONVERTING.get() || living.hurtTime > 0 || living.isDeadOrDying()) {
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
        com.curiats.returncapsule.event.ForcedDisplacementGuard.reflectDirect(living, loss);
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

    @Inject(method = "setHealth", at = @At("HEAD"), cancellable = true, require = 0)
    private void returncapsule$convertDirectHealthLoss(float health, CallbackInfo ci) {
        if (!((Object) this instanceof NeutralHumanoid humanoid) || humanoid.level().isClientSide) {
            return;
        }
        if (humanoid.isApplyingHit() || humanoid.bypassesProtections()) {
            return;
        }
        float loss = humanoid.getHealth() - health;
        if (loss <= 0.0F) {
            return;
        }
        if (health <= 0.0F) {
            // A write straight to zero is a kill, not a hit. Converting it would halve the loss and leave the entity
            // alive at half health, while letting it through unchanged would leave a zero health corpse that never ran
            // the vanilla death path (setHealth does not call die).
            ci.cancel();
            humanoid.dieFromDirectHealthWrite(humanoid.damageSources().mobAttack(humanoid.recentAttacker()));
            return;
        }
        ci.cancel();
        humanoid.setConvertedHit(true);
        try {
            // mob_attack, not generic: generic is in the vanilla bypasses_armor tag, which silently skipped the
            // humanoid's armour and toughness for every converted hit. The remembered attacker also keeps aggro and
            // the death message intact, since a direct health write carries no source of its own.
            humanoid.hurt(humanoid.damageSources().mobAttack(humanoid.recentAttacker()), loss);
        } finally {
            humanoid.setConvertedHit(false);
        }
    }
}
