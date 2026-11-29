package com.curiats.returncapsule.mixin;

import com.curiats.returncapsule.event.DownedState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While phasing the terrain layers are skipped, so the camera sees through walls like a spectator. */
@Mixin(LevelRenderer.class)
public abstract class PhasingXrayClientMixin {

    @Inject(method = "renderChunkLayer", at = @At("HEAD"), cancellable = true, require = 0)
    private void returncapsule$skipTerrain(RenderType type, PoseStack pose, double x, double y, double z,
                                           Matrix4f projection, CallbackInfo info) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.isShiftKeyDown()
                && DownedState.isDowned(minecraft.player)) {
            info.cancel();
        }
    }
}
