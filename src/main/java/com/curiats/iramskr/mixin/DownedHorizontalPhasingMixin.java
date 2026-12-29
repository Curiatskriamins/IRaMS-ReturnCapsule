package com.curiats.iramskr.mixin;

import com.curiats.iramskr.event.DownedState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class DownedHorizontalPhasingMixin {
    @Inject(method = "collide", at = @At("RETURN"), cancellable = true)
    private void iramskr$ignoreHorizontalCollision(Vec3 movement,
                                                    CallbackInfoReturnable<Vec3> info) {
        if (!((Object) this instanceof Player player) || player.isSpectator()
                || !DownedState.isDowned(player)) {
            return;
        }
        Vec3 resolved = info.getReturnValue();
        if (resolved != null) {
            info.setReturnValue(new Vec3(movement.x, resolved.y, movement.z));
        }
    }
}
