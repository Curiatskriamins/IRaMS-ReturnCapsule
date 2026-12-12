package com.curiats.iramskr.mixin;

import com.curiats.iramskr.compat.EyelibRegistryGuard;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "io.github.tt432.eyelib.bridge.behavior.adapter.BehaviorSpawnApplicator", remap = false)
public class EyelibSpawnGuardMixin {
    @Inject(method = "hasSyncedState", at = @At("HEAD"), cancellable = true, require = 0)
    private static void iramskr$skipMissingSyncedState(LivingEntity entity,
                                                             CallbackInfoReturnable<Boolean> info) {
        if (!EyelibRegistryGuard.hasSyncedState()) {
            info.setReturnValue(false);
        }
    }

    @Inject(method = "applyFreshSpawn", at = @At("HEAD"), cancellable = true, require = 0)
    private static void iramskr$skipMissingBehaviorData(LivingEntity entity, boolean sync,
                                                              CallbackInfo info) {
        if (!EyelibRegistryGuard.hasSyncedState() || !EyelibRegistryGuard.hasBehaviorData()) {
            info.cancel();
        }
    }
}
