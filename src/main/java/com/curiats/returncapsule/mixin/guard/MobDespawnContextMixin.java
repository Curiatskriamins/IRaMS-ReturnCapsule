package com.curiats.returncapsule.mixin.guard;
import com.curiats.returncapsule.guard.context.MobDespawnContext;


import com.curiats.returncapsule.guard.context.MobDespawnContext;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobDespawnContextMixin {
    @Inject(method = "checkDespawn", at = @At("HEAD"))
    private void returncapsule$enterDespawn(CallbackInfo info) {
        MobDespawnContext.enter();
    }

    @Inject(method = "checkDespawn", at = @At("RETURN"))
    private void returncapsule$exitDespawn(CallbackInfo info) {
        MobDespawnContext.exit();
    }
}
