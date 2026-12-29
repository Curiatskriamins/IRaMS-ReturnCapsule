package com.curiats.iramskr.mixin;

import com.curiats.iramskr.guard.anchor.AnchorRagdollGuard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.raiiiden.ragdollifiedreactions.server.ServerRagdolls", remap = false)
public class ReactionsExplosionGuardMixin {
    @Inject(method = "reactToBlast", at = @At("HEAD"), cancellable = true, require = 0)
    private static void iramskr$skipAnchoredRider(ServerPlayer player,
            @Coerce Object explosion, @Coerce Object velocity, CallbackInfo ci) {
        if (explosion instanceof Explosion blast && AnchorRagdollGuard.shouldSuppress(player, blast)) {
            ci.cancel();
        }
    }
}
