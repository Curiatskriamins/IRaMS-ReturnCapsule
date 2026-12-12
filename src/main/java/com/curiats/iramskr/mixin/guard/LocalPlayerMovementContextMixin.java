package com.curiats.iramskr.mixin.guard;

import com.curiats.iramskr.guard.context.ClientMovementContext;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMovementContextMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void iramskr$reset(CallbackInfo info) {
        ClientMovementContext.reset();
    }

    @Inject(method = "aiStep", at = @At("HEAD"))
    private void iramskr$enterAiStep(CallbackInfo info) {
        ClientMovementContext.enter();
    }

    @Inject(method = "aiStep", at = @At("RETURN"))
    private void iramskr$exitAiStep(CallbackInfo info) {
        ClientMovementContext.exit();
    }
}
