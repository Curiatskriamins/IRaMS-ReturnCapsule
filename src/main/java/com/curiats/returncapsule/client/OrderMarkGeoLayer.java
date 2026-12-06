package com.curiats.returncapsule.client;

import com.curiats.returncapsule.Config;
import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.registry.ModEffects;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * GeckoLib counterpart of OrderMarkLayer: a second render pass over the same geo
 * model with only the render type replaced, which is GeckoLib's documented way to
 * add a texture layer without touching the model.
 */
public class OrderMarkGeoLayer extends GeoRenderLayer<GeoAnimatable> {
    private static final ResourceLocation MARK_TEXTURE =
            ReturnCapsuleMod.id("textures/entity/order_mark_pale.png");

    private static final float SWIRL_SPEED = 0.01F;

    private static final ThreadLocal<Boolean> ACTIVE = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private static boolean warned;

    private static boolean drawn;

    public OrderMarkGeoLayer(GeoRenderer<GeoAnimatable> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, GeoAnimatable animatable, BakedGeoModel model,
                       RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                       float partialTick, int packedLight, int packedOverlay) {
        if (Boolean.TRUE.equals(ACTIVE.get())) {
            return;
        }
        if (!(animatable instanceof LivingEntity living)
                || !living.hasEffect(ModEffects.ORDER_MARK.get())) {
            return;
        }
        float elapsed = living.tickCount + partialTick;
        float scrollU = elapsed * SWIRL_SPEED % 1.0F;
        float scrollV = elapsed * SWIRL_SPEED * 0.7F % 1.0F;
        RenderType markType = Config.ORDER_MARK_SOLID.get()
                ? RenderType.entityTranslucentEmissive(MARK_TEXTURE)
                : RenderType.energySwirl(MARK_TEXTURE, scrollU, scrollV);
        ACTIVE.set(Boolean.TRUE);
        try {
            VertexConsumer markBuffer = bufferSource.getBuffer(markType);
            this.renderer.reRender(model, poseStack, bufferSource, animatable, markType, markBuffer,
                    partialTick, packedLight, packedOverlay, 1.0F, 1.0F, 1.0F, 1.0F);
            if (!drawn) {
                drawn = true;
                }
        } catch (Throwable throwable) {
            if (!warned) {
                warned = true;
                ReturnCapsuleMod.LOGGER.warn("[order_mark] geckolib layer failed: {}",
                        throwable.toString());
            }
        } finally {
            ACTIVE.set(Boolean.FALSE);
        }
    }
}
