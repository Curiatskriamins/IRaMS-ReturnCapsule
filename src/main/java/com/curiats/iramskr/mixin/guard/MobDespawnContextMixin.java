package com.curiats.iramskr.mixin.guard;

import com.curiats.iramskr.guard.context.MobDespawnContext;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobDespawnContextMixin {
    @Inject(method = "checkDespawn", at = @At("HEAD"))
    private void iramskr$enterDespawn(CallbackInfo info) {
        MobDespawnContext.enter();
    }

    @Inject(method = "checkDespawn", at = @At("RETURN"))
    private void iramskr$exitDespawn(CallbackInfo info) {
        MobDespawnContext.exit();
    }
}
