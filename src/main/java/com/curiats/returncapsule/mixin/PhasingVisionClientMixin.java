package com.curiats.returncapsule.mixin;

import com.curiats.returncapsule.event.DownedState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While phasing, drop the in-block / fluid screen overlays so the camera reads like a spectator view. */
@Mixin(ScreenEffectRenderer.class)
public abstract class PhasingVisionClientMixin {

    @Inject(method = "renderScreenEffect", at = @At("HEAD"), cancellable = true, require = 1)
    private static void returncapsule$phasingVision(Minecraft minecraft, PoseStack pose, CallbackInfo info) {
        if (minecraft.player != null && minecraft.player.isShiftKeyDown()
                && DownedState.isDowned(minecraft.player)) {
            info.cancel();
        }
    }
}
