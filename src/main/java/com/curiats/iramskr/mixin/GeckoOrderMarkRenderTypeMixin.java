package com.curiats.iramskr.mixin;

import com.curiats.iramskr.client.OrderMarkRender;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import software.bernie.geckolib.core.animatable.GeoAnimatable;

@Pseudo
@Mixin(targets = "software.bernie.geckolib.model.GeoModel", remap = false)
public abstract class GeckoOrderMarkRenderTypeMixin {
    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true, require = 0)
    private void iramskr$orderMarkRenderType(GeoAnimatable animatable, ResourceLocation texture,
            CallbackInfoReturnable<RenderType> cir) {
        if (animatable instanceof LivingEntity living && !(living instanceof Player)
                && !living.isInvisible()
                && OrderMarkRender.isMarked(living)) {
            cir.setReturnValue(OrderMarkRender.renderType(
                    living, Minecraft.getInstance().getPartialTick()));
        }
    }
}
