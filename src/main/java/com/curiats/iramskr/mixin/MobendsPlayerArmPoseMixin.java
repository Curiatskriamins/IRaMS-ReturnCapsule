package com.curiats.iramskr.mixin;

import com.curiats.iramskr.compat.mobends.MobendsArmTargetPose;
import goblinbob.mobends.core.definition.DefinedEntityData;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "goblinbob.mobends.core.client.BendsRenderer", remap = false)
public class MobendsPlayerArmPoseMixin {
    @Inject(method = "markBentDraw", at = @At("HEAD"), require = 0)
    private static void iramskr$taczArmPose(DefinedEntityData data, EntityModel<?> model, Matrix4fc entityFrame,
                                            float bodyYaw, CallbackInfo ci) {
        if (model instanceof HumanoidModel<?> humanoid) {
            MobendsArmTargetPose.apply(data, humanoid);
        }
    }

    private MobendsPlayerArmPoseMixin() {
    }
}
