package com.curiats.returncapsule.client;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.registry.ModEffects;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class OrderMarkLayer extends RenderLayer<LivingEntity, EntityModel<LivingEntity>> {
    private static final ResourceLocation MARK_TEXTURE =
            ReturnCapsuleMod.id("textures/entity/order_mark_pale.png");

    private static final ResourceLocation WITHER_ARMOR =
            ResourceLocation.tryBuild("minecraft", "textures/entity/wither/wither_armor.png");

    public OrderMarkLayer(RenderLayerParent<LivingEntity, EntityModel<LivingEntity>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, LivingEntity entity,
                       float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (!entity.hasEffect(ModEffects.ORDER_MARK.get())) {
            return;
        }
        boolean player = entity instanceof Player;
        ResourceLocation texture = player ? WITHER_ARMOR : MARK_TEXTURE;
        float tint = player ? 0.75F : 1.45F;
        float scroll = (entity.tickCount + partialTicks) * 0.01F;
        VertexConsumer consumer = com.curiats.returncapsule.Config.ORDER_MARK_SOLID.get()
                ? buffer.getBuffer(RenderType.entityCutoutNoCull(texture))
                : buffer.getBuffer(RenderType.energySwirl(texture, scroll % 1.0F, scroll * 0.7F % 1.0F));

        float thickness = (float) com.curiats.returncapsule.Config.ORDER_MARK_THICKNESS.get().doubleValue();
        EntityModel<LivingEntity> model = this.getParentModel();

        poseStack.pushPose();
        try {
            OrderMarkShell.begin(thickness);
            model.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY,
                    tint, tint, tint, 1.0F);
        } finally {
            OrderMarkShell.end();
            poseStack.popPose();
        }
    }
}
