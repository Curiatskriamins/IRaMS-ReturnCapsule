package com.curiats.returncapsule.mixin;

import com.curiats.returncapsule.event.AnchorFieldProtection;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Some mobs call destroyBlock / setBlock directly, which fires no Forge mob-griefing event. */
@Mixin(Level.class)
public abstract class AnchorFieldBlockGuardMixin {

    @Inject(method = "destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;I)Z",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void returncapsule$guardDestroy(BlockPos pos, boolean drop, Entity breaker, int flags,
                                            CallbackInfoReturnable<Boolean> cir) {
        if (AnchorFieldProtection.shouldBlockDestruction((Level) (Object) this, pos, breaker)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void returncapsule$guardMobSetBlock(BlockPos pos, BlockState state, int flags,
                                                CallbackInfoReturnable<Boolean> cir) {
        if (AnchorFieldProtection.shouldBlockDestruction((Level) (Object) this, pos)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void returncapsule$guardMobSetBlockFlags(BlockPos pos, BlockState state, int flags, int recursion,
                                                     CallbackInfoReturnable<Boolean> cir) {
        if (AnchorFieldProtection.shouldBlockDestruction((Level) (Object) this, pos)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "removeBlock(Lnet/minecraft/core/BlockPos;Z)Z", at = @At("HEAD"),
            cancellable = true, require = 0)
    private void returncapsule$guardMobRemoveBlock(BlockPos pos, boolean moving,
                                                   CallbackInfoReturnable<Boolean> cir) {
        if (AnchorFieldProtection.shouldBlockDestruction((Level) (Object) this, pos)) {
            cir.setReturnValue(false);
        }
    }
}
