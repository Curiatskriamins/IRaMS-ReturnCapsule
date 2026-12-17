package com.curiats.iramskr.mixin;

import com.curiats.iramskr.client.OrderMarkRender;
import com.curiats.iramskr.registry.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class OrderMarkRenderTypeMixin {
    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true, require = 0)
    private void iramskr$orderMarkRenderType(LivingEntity entity, boolean visible, boolean translucent,
            boolean glowing, CallbackInfoReturnable<RenderType> cir) {
        if ((visible || translucent) && entity.hasEffect(ModEffects.ORDER_MARK.get())) {
            cir.setReturnValue(OrderMarkRender.renderType(entity, Minecraft.getInstance().getPartialTick()));
        }
    }
}
