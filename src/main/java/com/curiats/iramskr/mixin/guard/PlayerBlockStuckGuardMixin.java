package com.curiats.iramskr.mixin.guard;

import com.curiats.iramskr.compat.PlayerEquipment;
import com.curiats.iramskr.guard.position.ForcedDisplacementGuard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class PlayerBlockStuckGuardMixin {

    @Inject(method = "makeStuckInBlock", at = @At("HEAD"), cancellable = true, require = 1)
    private void iramskr$guardStuckInBlock(BlockState state, Vec3 multiplier, CallbackInfo info) {
        if (!((Object) this instanceof ServerPlayer player)) {
            return;
        }
        if (ForcedDisplacementGuard.hasGuard(player) || PlayerEquipment.wearingFullSet(player)) {
            info.cancel();
        }
    }
}
