package com.curiats.returncapsule.mixin.guard;

import com.curiats.returncapsule.compat.PlayerEquipment;
import com.curiats.returncapsule.guard.damage.PlayerEquipmentDamage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerHurtMixin {
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true, require = 1)
    private void returncapsule$beginHurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof ServerPlayer player) {
            if (PlayerEquipmentDamage
                    .isLowDamageImmune(player, source, amount)) {
                cir.setReturnValue(false);
                return;
            }
            PlayerEquipment.remember(player, source);
            PlayerEquipment.markHurt(player);
        }
    }
}
