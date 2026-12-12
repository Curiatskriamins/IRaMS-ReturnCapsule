package com.curiats.iramskr.mixin.guard;

import com.curiats.iramskr.guard.context.ServerPlayerTickContext;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerTickContextMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void iramskr$enterPlayerTick(CallbackInfo info) {
        ServerPlayerTickContext.enter();
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void iramskr$exitPlayerTick(CallbackInfo info) {
        ServerPlayerTickContext.exit();
    }
}
