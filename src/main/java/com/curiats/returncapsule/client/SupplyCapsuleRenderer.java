package com.curiats.returncapsule.client;

import com.curiats.returncapsule.Config;
import com.curiats.returncapsule.entity.SupplyCapsuleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class SupplyCapsuleRenderer extends EntityRenderer<SupplyCapsuleEntity> {
    public SupplyCapsuleRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 1.6F;
        this.shadowStrength = 0.9F;
    }

    @Override
    public ResourceLocation getTextureLocation(SupplyCapsuleEntity entity) {
        return SupplyCapsuleGeoModel.TEXTURE;
    }

    @Override
    public void render(SupplyCapsuleEntity entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw + Config.MODEL_YAW_OFFSET.get().floatValue()));
        pose.scale(1.3F, 1.3F, 1.3F);
        SupplyCapsuleGeoModel.get().render(pose, buffer, packedLight, OverlayTexture.NO_OVERLAY, 0.0F);
        pose.popPose();
    }

    @Override
    protected boolean shouldShowName(SupplyCapsuleEntity entity) {
        return false;
    }
}
