package com.curiats.returncapsule.mixin;

import com.curiats.returncapsule.util.NewOrderControl;
import com.curiats.returncapsule.util.NewOrderStorage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public class SummonTargetGuardMixin {
    @Inject(method = "getTarget", at = @At("RETURN"), cancellable = true, require = 1)
    private void returncapsule$guardTarget(CallbackInfoReturnable<LivingEntity> cir) {
        LivingEntity target = cir.getReturnValue();
        if (target == null) {
            return;
        }
        Mob self = (Mob) (Object) this;
        boolean summon = NewOrderStorage.isSummon(self);
        boolean ridden = self.getFirstPassenger() instanceof ServerPlayer;

        if (summon || ridden) {
            if (target instanceof Player) {
                cir.setReturnValue(null);
                return;
            }
            if (summon && NewOrderStorage.isSummon(target)) {
                cir.setReturnValue(null);
                return;
            }
        }

        if (target instanceof Player player
                && player.getVehicle() instanceof Mob vehicle
                && vehicle != self
                && NewOrderControl.isControlling(player, vehicle)) {
            cir.setReturnValue(vehicle);
        }
    }
}
