package com.curiats.returncapsule.mixin;

import com.curiats.returncapsule.event.DownedState;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class DownedPhasingClientMixin {

    private static boolean returncapsule$phased;

    private static boolean returncapsule$phasing(LocalPlayer player) {
        return DownedState.isDowned(player) && player.isShiftKeyDown();
    }

    /** Before gravity/travel: zero the vertical speed and disable gravity so the player cannot sink. */
    @Inject(method = "aiStep", at = @At("HEAD"))
    private void returncapsule$pinVerticalBeforeTravel(CallbackInfo info) {
        LocalPlayer player = (LocalPlayer) (Object) this;
        if (returncapsule$phasing(player)) {
            player.setNoGravity(true);
            player.setDeltaMovement(player.getDeltaMovement().x, 0.0D, player.getDeltaMovement().z);
        }
    }

    @Inject(method = "aiStep", at = @At("RETURN"))
    private void returncapsule$pinVertical(CallbackInfo info) {
        LocalPlayer player = (LocalPlayer) (Object) this;
        if (returncapsule$phasing(player)) {
            player.noPhysics = true;
            player.setDeltaMovement(player.getDeltaMovement().x, 0.0D, player.getDeltaMovement().z);
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void returncapsule$phase(CallbackInfo info) {
        LocalPlayer player = (LocalPlayer) (Object) this;
        boolean phase = returncapsule$phasing(player);
        player.noPhysics = phase;
        if (phase) {
            returncapsule$phased = true;
            player.setNoGravity(true);
            player.setDeltaMovement(player.getDeltaMovement().x, 0.0D, player.getDeltaMovement().z);
        } else if (returncapsule$phased) {
            returncapsule$phased = false;
            player.setNoGravity(false);
        }
    }
}
