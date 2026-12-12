package com.curiats.iramskr.mixin.guard;

import com.curiats.iramskr.guard.motion.FrozenDisplay;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "mods.flammpfeil.slashblade.util.TargetSelector$AttackablePredicate", remap = false)
public abstract class SlashBladeDisplayTargetMixin {

    @Inject(method = "test(Lnet/minecraft/world/entity/LivingEntity;)Z",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void iramskr$skipDisplay(LivingEntity entity, CallbackInfoReturnable<Boolean> info) {
        if (FrozenDisplay.isDisplay(entity)) {
            info.setReturnValue(false);
        }
    }
}
