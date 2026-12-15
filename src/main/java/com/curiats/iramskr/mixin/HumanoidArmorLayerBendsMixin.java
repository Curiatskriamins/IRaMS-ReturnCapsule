package com.curiats.iramskr.mixin;

import com.curiats.iramskr.compat.mobends.MobendsArmorPose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidArmorLayer.class)
public class HumanoidArmorLayerBendsMixin {
    private static final String RENDER_ARMOR_PIECE =
            "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;)V";

    @Unique
    private float[][] iramskr$saved;
    @Unique
    private ModelPart[] iramskr$parts;

    @Inject(method = RENDER_ARMOR_PIECE, at = @At("HEAD"), require = 0)
    private void iramskr$bend(PoseStack poseStack, MultiBufferSource buffer, LivingEntity entity, EquipmentSlot slot,
                              int packedLight, HumanoidModel<?> model, CallbackInfo ci) {
        iramskr$parts = null;
        iramskr$saved = null;
        float[][] pose = MobendsArmorPose.rotations();
        if (pose == null) {
            return;
        }
        HumanoidModel<?> parent = iramskr$parent();
        if (parent == null) {
            return;
        }
        ModelPart[] parts = new ModelPart[]{parent.head, parent.body, parent.rightArm, parent.leftArm, parent.rightLeg, parent.leftLeg};
        float[][] saved = new float[parts.length][];
        for (int i = 0; i < parts.length; i++) {
            if (pose[i] == null || parts[i] == null) {
                continue;
            }
            saved[i] = new float[]{parts[i].xRot, parts[i].yRot, parts[i].zRot};
            parts[i].xRot = pose[i][0];
            parts[i].yRot = pose[i][1];
            parts[i].zRot = pose[i][2];
        }
        iramskr$parts = parts;
        iramskr$saved = saved;
    }

    @Inject(method = RENDER_ARMOR_PIECE, at = @At("RETURN"), require = 0)
    private void iramskr$restore(PoseStack poseStack, MultiBufferSource buffer, LivingEntity entity, EquipmentSlot slot,
                                 int packedLight, HumanoidModel<?> model, CallbackInfo ci) {
        ModelPart[] parts = iramskr$parts;
        float[][] saved = iramskr$saved;
        iramskr$parts = null;
        iramskr$saved = null;
        if (parts == null || saved == null) {
            return;
        }
        for (int i = 0; i < parts.length; i++) {
            if (saved[i] == null || parts[i] == null) {
                continue;
            }
            parts[i].xRot = saved[i][0];
            parts[i].yRot = saved[i][1];
            parts[i].zRot = saved[i][2];
        }
    }

    @Unique
    @SuppressWarnings({"rawtypes", "unchecked"})
    private HumanoidModel<?> iramskr$parent() {
        Object model = ((RenderLayer) (Object) this).getParentModel();
        return model instanceof HumanoidModel<?> humanoid ? humanoid : null;
    }

    private HumanoidArmorLayerBendsMixin() {
    }
}
