package com.curiats.iramskr.mixin;

import com.curiats.iramskr.compat.packengine.PackEngineBoneTracker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.raiiiden.packengine.client.geo.GeoMeshRenderer;
import com.raiiiden.packengine.engine.anim.BonePose;
import com.raiiiden.packengine.engine.geo.GeoModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.raiiiden.packengine.client.geo.GeoMeshRenderer", remap = false)
public class PackEngineBoneTrackerMixin {
    @Inject(method = "renderBone", at = @At("HEAD"), require = 0)
    private static void iramskr$pushBone(GeoModel model, int boneIndex, BonePose pose, PoseStack poseStack,
                                         VertexConsumer consumer, int packedLight, int packedOverlay,
                                         float red, float green, float blue, float alpha,
                                         GeoMeshRenderer.BoneHook hook, CallbackInfo ci) {
        PackEngineBoneTracker.push(model, boneIndex);
    }

    @Inject(method = "renderBone", at = @At("RETURN"), require = 0)
    private static void iramskr$popBone(GeoModel model, int boneIndex, BonePose pose, PoseStack poseStack,
                                        VertexConsumer consumer, int packedLight, int packedOverlay,
                                        float red, float green, float blue, float alpha,
                                        GeoMeshRenderer.BoneHook hook, CallbackInfo ci) {
        PackEngineBoneTracker.pop();
    }

    private PackEngineBoneTrackerMixin() {
    }
}
