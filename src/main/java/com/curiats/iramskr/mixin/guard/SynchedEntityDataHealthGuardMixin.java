package com.curiats.iramskr.mixin.guard;

import com.curiats.iramskr.Config;
import com.curiats.iramskr.compat.PlayerEquipment;
import com.curiats.iramskr.event.CounterattackDeterminationEvents;
import com.curiats.iramskr.event.DownedState;
import com.curiats.iramskr.guard.anchor.AnchorGuardHealth;
import com.curiats.iramskr.guard.context.ServerHurtContext;
import com.curiats.iramskr.guard.health.DirectHealthWriteGuard;
import com.curiats.iramskr.guard.health.HealthProtection;
import com.curiats.iramskr.mixin.LivingEntityHealthAccessor;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SynchedEntityData.class)
public abstract class SynchedEntityDataHealthGuardMixin {
    @Shadow
    @Final
    private Entity entity;

    @Inject(
            method = "set(Lnet/minecraft/network/syncher/EntityDataAccessor;Ljava/lang/Object;Z)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0)
    private <T> void iramskr$guardDirectHealthWrite(EntityDataAccessor<T> accessor, T value,
            boolean force, CallbackInfo ci) {
        if (!(this.entity instanceof ServerPlayer player)) {
            return;
        }
        if (!(value instanceof Float proposed) || player.level().isClientSide
                || accessor != LivingEntityHealthAccessor.iramskr$healthData()) {
            return;
        }
        if (AnchorGuardHealth.isApplying()) {
            return;
        }
        AnchorGuardHealth.ensureState(player);
        if (AnchorGuardHealth.enabled(player)) {
            ci.cancel();
            return;
        }
        if (DownedState.isDowned(player)) {
            if (!DirectHealthWriteGuard.isAllowed()) {
                ci.cancel();
            }
            return;
        }
        float currentHealth = player.getHealth();
        if (currentHealth > 0.0F
                && (Float.isNaN(proposed) || proposed < currentHealth - 0.0001F)
                && !ServerHurtContext.inside()
                && !PlayerEquipment.isPaying(player)
                && !DirectHealthWriteGuard.isAllowed()
                && !AnchorGuardHealth.isApplying()
                && CounterattackDeterminationEvents.absorbDirect(player,
                        Float.isNaN(proposed) || proposed < 0.0F ? currentHealth : currentHealth - proposed)) {
            HealthProtection.cancelExpected(player);
            ci.cancel();
            return;
        }
        if (!Config.EQUIPMENT_SET_ENABLED.get() || !PlayerEquipment.wearingFullSet(player)) {
            return;
        }
        float current = player.getHealth();
        if (current <= 0.0F) {
            return;
        }
        boolean drop = Float.isNaN(proposed) || proposed < current - 0.0001F;
        if (!drop) {
            return;
        }
        if (ServerHurtContext.inside() || PlayerEquipment.isPaying(player)
                || DirectHealthWriteGuard.isAllowed()) {
            return;
        }
        ci.cancel();
        float loss = Float.isNaN(proposed) || proposed < 0.0F ? current : current - proposed;
        if (loss > 0.0F) {
            player.hurt(player.damageSources().generic(), loss);
        }
    }
}
