package com.curiats.returncapsule.client;

import com.curiats.returncapsule.Config;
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

/**
 * Second render pass over the entity's own model, following the vanilla
 * EnergySwirlLayer pattern: identical geometry, only the render type changes.
 * No vertex or UV editing is involved.
 */
public class OrderMarkLayer extends RenderLayer<LivingEntity, EntityModel<LivingEntity>> {
    private static final ResourceLocation MARK_TEXTURE =
            ReturnCapsuleMod.id("textures/entity/order_mark_pale.png");

    private static final ResourceLocation WITHER_ARMOR =
            ResourceLocation.tryBuild("minecraft", "textures/entity/wither/wither_armor.png");

    private static final ResourceLocation SOLID_TEXTURE =
            ReturnCapsuleMod.id("textures/entity/order_mark_solid.png");

    private static final float SOLID_ALPHA = 0.55F;

    private static final float SWIRL_SPEED = 0.01F;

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
        boolean solid = Config.ORDER_MARK_SOLID.get();
        ResourceLocation texture = solid ? SOLID_TEXTURE : player ? WITHER_ARMOR : MARK_TEXTURE;
        float tint = player ? 0.75F : 1.0F;
        float elapsed = entity.tickCount + partialTicks;
        float scrollU = elapsed * SWIRL_SPEED % 1.0F;
        float scrollV = elapsed * SWIRL_SPEED * 0.7F % 1.0F;
        VertexConsumer consumer = solid
                ? buffer.getBuffer(RenderType.entityTranslucentEmissive(texture))
                : buffer.getBuffer(RenderType.energySwirl(texture, scrollU, scrollV));
        int color = Config.ORDER_MARK_TINT.get();
        float red = solid ? ((color >> 16) & 0xFF) / 255.0F : tint;
        float green = solid ? ((color >> 8) & 0xFF) / 255.0F : tint;
        float blue = solid ? (color & 0xFF) / 255.0F : tint;
        float alpha = solid ? SOLID_ALPHA : (float) Config.ORDER_MARK_ALPHA.get().doubleValue();

        EntityModel<LivingEntity> model = this.getParentModel();
        float thickness = (float) Config.ORDER_MARK_THICKNESS.get().doubleValue();
        poseStack.pushPose();
        try {
            OrderMarkShell.begin(thickness);
            model.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY,
                    red, green, blue, alpha);
        } finally {
            OrderMarkShell.end();
            poseStack.popPose();
        }
    }
}
