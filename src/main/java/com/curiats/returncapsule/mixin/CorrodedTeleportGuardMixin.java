package com.curiats.returncapsule.mixin;

import com.curiats.returncapsule.event.StructuralCorrosionEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Structural corrosion pins mobs: their teleports (enderman, shulker, scripted jumps) are refused. */
@Mixin(Entity.class)
public abstract class CorrodedTeleportGuardMixin {

    @Inject(method = "teleportTo(DDD)V", at = @At("HEAD"), cancellable = true, require = 1)
    private void returncapsule$refuseCorrodedTeleport(double x, double y, double z, CallbackInfo info) {
        if ((Object) this instanceof net.minecraft.world.entity.LivingEntity living
                && !(living instanceof Player) && StructuralCorrosionEvents.canPin(living)) {
            info.cancel();
        }
    }

    @Inject(method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void returncapsule$refuseCorrodedTeleport(ServerLevel level, double x, double y, double z,
                                                      java.util.Set<?> relatives, float yaw, float pitch,
                                                      CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof net.minecraft.world.entity.LivingEntity living
                && !(living instanceof Player) && StructuralCorrosionEvents.canPin(living)) {
            cir.setReturnValue(false);
        }
    }
}
