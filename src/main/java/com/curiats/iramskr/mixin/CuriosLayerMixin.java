package com.curiats.iramskr.mixin;

import com.curiats.iramskr.compat.mobends.MobendsArmorHook;
import com.curiats.iramskr.compat.mobends.MobendsArmorPose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "top.theillusivec4.curios.client.render.CuriosLayer", remap = false)
public class CuriosLayerMixin {
    @Unique
    private MobendsArmorHook iramskr$hook;

    @Inject(method = "render", at = @At("HEAD"), require = 0)
    private void iramskr$bend(PoseStack poseStack, MultiBufferSource buffer, int packedLight, LivingEntity entity,
                              float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                              float netHeadYaw, float headPitch, CallbackInfo ci) {
        MobendsArmorPose.Pose pose = MobendsArmorPose.poseCurrentFrame();
        if (pose == null) {
            return;
        }
        Object model = ((RenderLayer<?, ?>) (Object) this).getParentModel();
        if (model instanceof HumanoidModel<?> humanoid) {
            iramskr$hook().beginPartsOnly(humanoid, pose);
        }
    }

    @Inject(method = "render", at = @At("RETURN"), require = 0)
    private void iramskr$restore(PoseStack poseStack, MultiBufferSource buffer, int packedLight, LivingEntity entity,
                                 float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                                 float netHeadYaw, float headPitch, CallbackInfo ci) {
        iramskr$hook().end(buffer);
    }

    @Unique
    private MobendsArmorHook iramskr$hook() {
        if (iramskr$hook == null) {
            iramskr$hook = new MobendsArmorHook();
        }
        return iramskr$hook;
    }

    private CuriosLayerMixin() {
    }
}
