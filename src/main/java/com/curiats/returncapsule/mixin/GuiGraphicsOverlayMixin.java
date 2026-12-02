package com.curiats.returncapsule.mixin;

import com.curiats.returncapsule.client.OverlayCoverage;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsOverlayMixin {
    @Inject(method = "blit(Lnet/minecraft/resources/ResourceLocation;IIIIFFIIII)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void returncapsule$guardLargeOverlay(ResourceLocation texture, int x, int y, int width, int height,
            float uOffset, float vOffset, int uWidth, int vHeight, int textureWidth, int textureHeight,
            CallbackInfo info) {
        if (OverlayCoverage.shouldSuppress(texture, width, height)) {
            info.cancel();
        }
    }

    @Inject(method = "blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void returncapsule$guardLegacyOverlay(ResourceLocation texture, int x, int y, int uOffset, int vOffset,
            int width, int height, CallbackInfo info) {
        if (OverlayCoverage.shouldSuppress(texture, width, height)) {
            info.cancel();
        }
    }

    @Inject(method = "blit(Lnet/minecraft/resources/ResourceLocation;IIFFIIII)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void returncapsule$guardSizedOverlay(ResourceLocation texture, int x, int y, float uOffset, float vOffset,
            int uWidth, int vHeight, int textureWidth, int textureHeight, CallbackInfo info) {
        if (OverlayCoverage.shouldSuppress(texture, uWidth, vHeight)) {
            info.cancel();
        }
    }
}
