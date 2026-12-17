package com.curiats.iramskr.mixin;

import com.curiats.iramskr.client.OrderMarkRender;
import com.curiats.iramskr.registry.ModEffects;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EnderDragonRenderer.class)
public abstract class EnderDragonOrderMarkMixin {
    private static final String RENDER =
            "render(Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;FFLcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

    @Redirect(
            method = RENDER,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/MultiBufferSource;getBuffer(Lnet/minecraft/client/renderer/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;",
                    ordinal = 2),
            require = 0)
    private VertexConsumer iramskr$orderMarkDragonBody(MultiBufferSource source, RenderType type,
            EnderDragon dragon, float entityYaw, float partialTicks, PoseStack poseStack,
            MultiBufferSource buffer, int packedLight) {
        return iramskr$orderMarkBuffer(source, type, dragon, partialTicks);
    }

    @Redirect(
            method = RENDER,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/MultiBufferSource;getBuffer(Lnet/minecraft/client/renderer/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;",
                    ordinal = 3),
            require = 0)
    private VertexConsumer iramskr$orderMarkDragonEyes(MultiBufferSource source, RenderType type,
            EnderDragon dragon, float entityYaw, float partialTicks, PoseStack poseStack,
            MultiBufferSource buffer, int packedLight) {
        return iramskr$orderMarkBuffer(source, type, dragon, partialTicks);
    }

    private static VertexConsumer iramskr$orderMarkBuffer(MultiBufferSource source, RenderType original,
            EnderDragon dragon, float partialTicks) {
        if (!dragon.isInvisible() && dragon.hasEffect(ModEffects.ORDER_MARK.get())) {
            return source.getBuffer(OrderMarkRender.renderType(dragon, partialTicks));
        }
        return source.getBuffer(original);
    }
}
