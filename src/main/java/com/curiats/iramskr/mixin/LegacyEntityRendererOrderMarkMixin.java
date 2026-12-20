package com.curiats.iramskr.mixin;

import com.curiats.iramskr.client.LegacyOrderMarkContext;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "org.kylepitcock.legacyconnector.v1_12_2.client.LegacyEntityRenderer1122", remap = false)
public abstract class LegacyEntityRendererOrderMarkMixin {
    @Inject(method = "m_7392_", at = @At("HEAD"), require = 0)
    private void iramskr$enterOrderMark(Entity entity, float entityYaw, float partialTicks,
            PoseStack poseStack, MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        LegacyOrderMarkContext.enter(entity, buffer, partialTicks);
    }

    @Inject(method = "m_7392_", at = @At("RETURN"), require = 0)
    private void iramskr$leaveOrderMark(Entity entity, float entityYaw, float partialTicks,
            PoseStack poseStack, MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        LegacyOrderMarkContext.exit();
    }
}
