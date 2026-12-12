package com.curiats.iramskr.mixin;

import com.curiats.iramskr.event.InhibitorHoming;
import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractArrow.class)
public abstract class AbstractArrowHomingMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void iramskr$home(CallbackInfo info) {
        InhibitorHoming.tickArrow((AbstractArrow) (Object) this);
    }
}
