package com.curiats.iramskr.mixin;

import com.curiats.iramskr.client.LegacyOrderMarkContext;
import com.curiats.iramskr.client.OrderMarkRender;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "org.kylepitcock.legacyconnector.v1_7_10.client.RenderContext", remap = false)
public abstract class LegacyRenderContextOrderMarkMixin {
    @Inject(method = "modelBuffer", at = @At("HEAD"), cancellable = true, require = 0)
    private static void iramskr$orderMarkModelBuffer(CallbackInfoReturnable<VertexConsumer> cir) {
        LegacyOrderMarkContext context = LegacyOrderMarkContext.current();
        if (context != null && context.isActive()) {
            cir.setReturnValue(context.buffers().getBuffer(
                    OrderMarkRender.renderType(context.living(), context.partialTicks())));
        }
    }
}
