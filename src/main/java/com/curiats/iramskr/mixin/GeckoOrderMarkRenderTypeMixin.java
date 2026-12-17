package com.curiats.iramskr.mixin;

import com.curiats.iramskr.client.OrderMarkRender;
import com.curiats.iramskr.registry.ModEffects;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import software.bernie.geckolib.core.animatable.GeoAnimatable;

@Pseudo
@Mixin(targets = "software.bernie.geckolib.renderer.GeoRenderer", remap = false)
public interface GeckoOrderMarkRenderTypeMixin {
    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true, require = 0)
    private void iramskr$orderMarkRenderType(GeoAnimatable animatable, ResourceLocation texture,
            MultiBufferSource buffer, float partialTick, CallbackInfoReturnable<RenderType> cir) {
        if (animatable instanceof LivingEntity living && !living.isInvisible()
                && living.hasEffect(ModEffects.ORDER_MARK.get())) {
            cir.setReturnValue(OrderMarkRender.renderType(living, partialTick));
        }
    }
}
