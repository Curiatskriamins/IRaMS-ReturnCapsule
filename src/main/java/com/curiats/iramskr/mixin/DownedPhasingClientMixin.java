package com.curiats.iramskr.mixin;

import com.curiats.iramskr.event.DownedState;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class DownedPhasingClientMixin {
    private static boolean iramskr$phased;

    private static boolean iramskr$phasing(LocalPlayer player) {
        return DownedState.isDowned(player) && player.isShiftKeyDown();
    }

    @Inject(method = "aiStep", at = @At("HEAD"))
    private void iramskr$pinVerticalBeforeTravel(CallbackInfo info) {
        LocalPlayer player = (LocalPlayer) (Object) this;
        if (iramskr$phasing(player)) {
            player.setNoGravity(true);
            player.setDeltaMovement(player.getDeltaMovement().x, 0.0D, player.getDeltaMovement().z);
        }
    }

    @Inject(method = "aiStep", at = @At("RETURN"))
    private void iramskr$pinVertical(CallbackInfo info) {
        LocalPlayer player = (LocalPlayer) (Object) this;
        if (iramskr$phasing(player)) {
            player.noPhysics = true;
            player.setDeltaMovement(player.getDeltaMovement().x, 0.0D, player.getDeltaMovement().z);
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void iramskr$phase(CallbackInfo info) {
        LocalPlayer player = (LocalPlayer) (Object) this;
        boolean phase = iramskr$phasing(player);
        player.noPhysics = phase;
        if (phase) {
            iramskr$phased = true;
            player.setNoGravity(true);
            player.setDeltaMovement(player.getDeltaMovement().x, 0.0D, player.getDeltaMovement().z);
        } else if (iramskr$phased) {
            iramskr$phased = false;
            player.setNoGravity(false);
        }
    }
}
