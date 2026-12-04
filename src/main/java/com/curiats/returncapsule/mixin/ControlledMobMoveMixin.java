package com.curiats.returncapsule.mixin;

import com.curiats.returncapsule.util.NewOrderControl;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public class ControlledMobMoveMixin {
    @Inject(method = "serverAiStep", require = 1,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/ai/control/MoveControl;tick()V"))
    private void returncapsule$driveBeforeMoveControl(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        if (!self.level().isClientSide) {
            NewOrderControl.drive(self);
        }
    }
}
