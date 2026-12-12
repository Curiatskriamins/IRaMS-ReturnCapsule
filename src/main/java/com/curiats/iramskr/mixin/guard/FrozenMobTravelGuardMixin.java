package com.curiats.iramskr.mixin.guard;

import com.curiats.iramskr.event.InhibitorRemains;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class FrozenMobTravelGuardMixin {
    @Inject(method = "travel", at = @At("HEAD"), cancellable = true, require = 1)
    private void iramskr$freezeTravel(Vec3 motion, CallbackInfo info) {
        if ((Object) this instanceof Mob mob && InhibitorRemains.isFrozen(mob)) {
            info.cancel();
        }
    }
}
