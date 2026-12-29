package com.curiats.iramskr.mixin;

import com.curiats.iramskr.event.DownedState;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.raiiiden.ragdollifiedreactions.server.ServerRagdolls", remap = false)
public class ReactionsDownedGuardMixin {
    @Inject(method = "requestStart", at = @At("HEAD"), cancellable = true, require = 0)
    private static void iramskr$skipWhileDowned(ServerPlayer player,
            @Coerce Object trigger, @Coerce Object velocity, CallbackInfo ci) {
        if (DownedState.isDowned(player)) {
            ci.cancel();
        }
    }
}
