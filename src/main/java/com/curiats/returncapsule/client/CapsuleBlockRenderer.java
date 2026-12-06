package com.curiats.returncapsule.client;

import com.curiats.returncapsule.Config;
import com.curiats.returncapsule.block.SupplyCapsuleBlock;
import com.curiats.returncapsule.block.SupplyCapsuleBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

public class CapsuleBlockRenderer implements BlockEntityRenderer<SupplyCapsuleBlockEntity> {
    public CapsuleBlockRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SupplyCapsuleBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int overlay) {
        Direction facing = blockEntity.getBlockState().getValue(SupplyCapsuleBlock.FACING);
        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);

        pose.mulPose(Axis.YP.rotationDegrees(180.0F - facing.toYRot() + Config.MODEL_YAW_OFFSET.get().floatValue()));
        float lidProgress = blockEntity.getLidProgress(partialTick);
        if (blockEntity.manned()) {
            MannedCapsuleGeoModel.get().render(pose, buffer, packedLight, overlay);
        } else {
            SupplyCapsuleGeoModel.get().render(pose, buffer, packedLight, overlay, lidProgress);
        }
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(SupplyCapsuleBlockEntity blockEntity) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }
}
