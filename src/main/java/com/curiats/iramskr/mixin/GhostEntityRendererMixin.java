package com.curiats.iramskr.mixin;

import com.curiats.iramskr.client.ghost.GhostRenderManager;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class GhostEntityRendererMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void iramskr$captureGhost(Entity entity, float yaw, float partial, PoseStack pose,
                                      MultiBufferSource buffer, int light, CallbackInfo info) {
        if (!((Object) this instanceof LivingEntityRenderer) && entity instanceof LivingEntity living
                && GhostRenderManager.shouldCaptureGeneric(living)
                && GhostRenderManager.captureGeneric(living, (EntityRenderer) (Object) this,
                        partial, pose, light)) {
            info.cancel();
        }
    }
}
