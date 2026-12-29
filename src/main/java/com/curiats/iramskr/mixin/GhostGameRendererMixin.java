package com.curiats.iramskr.mixin;

import com.curiats.iramskr.client.ghost.GhostRenderManager;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GhostGameRendererMixin {
    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void iramskr$flushGhostAfterLevel(float partialTicks, long finishTimeNano,
                                               PoseStack poseStack, CallbackInfo info) {
        GhostRenderManager.flushDeferred();
    }
}
