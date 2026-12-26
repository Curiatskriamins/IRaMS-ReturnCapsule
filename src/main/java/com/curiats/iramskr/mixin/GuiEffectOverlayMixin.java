package com.curiats.iramskr.mixin;

import com.curiats.iramskr.client.OverlayCoverage;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class GuiEffectOverlayMixin {
    @Inject(method = "renderTextureOverlay", at = @At("HEAD"), cancellable = true, require = 1)
    private void iramskr$guardTextureOverlay(GuiGraphics graphics, ResourceLocation texture,
                                             float alpha, CallbackInfo info) {
        if (OverlayCoverage.shouldSuppressOverlay()) {
            info.cancel();
        }
    }

    @Inject(method = "renderPortalOverlay", at = @At("HEAD"), cancellable = true, require = 1)
    private void iramskr$guardPortalOverlay(GuiGraphics graphics, float alpha, CallbackInfo info) {
        if (OverlayCoverage.shouldSuppressOverlay()) {
            info.cancel();
        }
    }
}
