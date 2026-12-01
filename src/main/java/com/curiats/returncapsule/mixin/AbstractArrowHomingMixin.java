package com.curiats.returncapsule.mixin;

import com.curiats.returncapsule.event.InhibitorHoming;
import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractArrow.class)
public abstract class AbstractArrowHomingMixin {

    @Inject(method = "tick", at = @At("TAIL"))
    private void returncapsule$home(CallbackInfo info) {
        InhibitorHoming.tickArrow((AbstractArrow) (Object) this);
    }
}
