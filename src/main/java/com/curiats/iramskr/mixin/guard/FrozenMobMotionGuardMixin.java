package com.curiats.iramskr.mixin.guard;

import com.curiats.iramskr.event.InhibitorRemains;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class FrozenMobMotionGuardMixin {

    @Inject(method = "setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V", at = @At("HEAD"),
            cancellable = true, require = 1)
    private void iramskr$freezeMotion(Vec3 motion, CallbackInfo info) {
        if ((Object) this instanceof Mob mob && InhibitorRemains.isFrozen(mob)) {
            info.cancel();
        }
    }

    @Inject(method = "setDeltaMovement(DDD)V", at = @At("HEAD"), cancellable = true, require = 1)
    private void iramskr$freezeMotion(double x, double y, double z, CallbackInfo info) {
        if ((Object) this instanceof Mob mob && InhibitorRemains.isFrozen(mob)) {
            info.cancel();
        }
    }

    @Inject(method = "move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void iramskr$freezeMove(MoverType mover, Vec3 motion, CallbackInfo info) {
        if ((Object) this instanceof Mob mob && InhibitorRemains.isFrozen(mob)) {
            info.cancel();
        }
    }

    @Inject(method = "setPosRaw(DDD)V", at = @At("HEAD"), cancellable = true, require = 1)
    private void iramskr$freezePos(double x, double y, double z, CallbackInfo info) {
        if ((Object) this instanceof Mob mob && InhibitorRemains.isFrozen(mob)) {
            info.cancel();
        }
    }
}
