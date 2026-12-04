package com.curiats.returncapsule.mixin;

import com.curiats.returncapsule.client.OrderMarkShell;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelPart.Cube.class)
public class CubeInflateMixin {
    @Inject(method = "compile", at = @At("HEAD"), require = 1)
    private void returncapsule$inflateBefore(PoseStack.Pose pose, VertexConsumer buffer, int packedLight,
                                             int packedOverlay, float red, float green, float blue,
                                             float alpha, CallbackInfo ci) {
        OrderMarkShell.apply(this);
    }

    @Inject(method = "compile", at = @At("RETURN"), require = 1)
    private void returncapsule$inflateAfter(PoseStack.Pose pose, VertexConsumer buffer, int packedLight,
                                            int packedOverlay, float red, float green, float blue,
                                            float alpha, CallbackInfo ci) {
        OrderMarkShell.restore(this);
    }
}
