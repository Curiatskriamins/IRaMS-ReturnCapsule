package com.curiats.iramskr.mixin.guard;

import com.curiats.iramskr.compat.PlayerEquipment;
import com.curiats.iramskr.entity.humanoid.NeutralHumanoid;
import com.curiats.iramskr.guard.position.ForcedDisplacementGuard;
import com.curiats.iramskr.guard.context.TickingContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class PlayerMountGuardMixin {
    @Inject(method = "addPassenger", at = @At("HEAD"), cancellable = true, require = 1)
    private void iramskr$guardDirectPassenger(Entity passenger, CallbackInfo info) {
        if (!(passenger instanceof ServerPlayer player) || (Object) this instanceof Player) {
            return;
        }
        Entity actor = TickingContext.current();
        if (actor instanceof LivingEntity living && !(living instanceof Player)
                && !(living instanceof NeutralHumanoid)) {
            info.cancel();
        }
    }

    @Inject(method = "startRiding(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"),
            cancellable = true, require = 1)
    private void iramskr$guardForcedMountOneArg(Entity vehicle, CallbackInfoReturnable<Boolean> info) {
        if (!((Object) this instanceof ServerPlayer player) || vehicle instanceof Player) {
            return;
        }
        Entity actor = TickingContext.current();
        if (actor instanceof LivingEntity living && !(living instanceof Player)
                && !(living instanceof NeutralHumanoid)) {
            info.setReturnValue(false);
        }
    }

    @Inject(method = "startRiding(Lnet/minecraft/world/entity/Entity;Z)Z", at = @At("HEAD"),
            cancellable = true, require = 1)
    private void iramskr$guardForcedMount(Entity vehicle, boolean force,
            CallbackInfoReturnable<Boolean> info) {
        if (!((Object) this instanceof ServerPlayer player) || vehicle instanceof Player) {
            return;
        }
        Entity actor = TickingContext.current();
        if (actor instanceof LivingEntity living && !(living instanceof Player)
                && !(living instanceof NeutralHumanoid)) {
            info.setReturnValue(false);
        }
    }
}
