package com.curiats.iramskr.mixin;

import com.curiats.iramskr.client.OrderMarkLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(LivingEntityRenderer.class)
public abstract class OrderMarkSwirlMixin {
    @Shadow
    @Final
    protected List<RenderLayer<LivingEntity, EntityModel<LivingEntity>>> layers;

    private boolean iramskr$added;

    @SuppressWarnings("unchecked")
    @Inject(method = "render", at = @At("HEAD"), require = 1)
    private void iramskr$insertOrderMark(LivingEntity entity, float entityYaw, float partialTicks,
                                               PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                               CallbackInfo ci) {
        if (iramskr$added || !(entity instanceof Player)) {
            return;
        }
        iramskr$added = true;
        layers.add(new OrderMarkLayer(
                (RenderLayerParent<LivingEntity, EntityModel<LivingEntity>>) (Object) this));
    }
}
