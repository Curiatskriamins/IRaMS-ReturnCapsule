package com.curiats.iramskr.mixin;

import com.curiats.iramskr.event.DownedState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class DownedPickableMixin {
    @Inject(method = "isPickable", at = @At("HEAD"), cancellable = true, require = 0)
    private void iramskr$downedNotPickable(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Player player && DownedState.isDowned(player)) {
            cir.setReturnValue(false);
        }
    }
}
