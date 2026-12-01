package com.curiats.returncapsule.mixin;

import com.curiats.returncapsule.event.ConversionGuard;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class MobConvertToSnapshotMixin {

    @Inject(method = "convertTo", at = @At("HEAD"), require = 0)
    private void returncapsule$preSnapshot(EntityType<?> type, boolean keepEquipment,
            CallbackInfoReturnable<Mob> info) {
        ConversionGuard.capturePreConversion((Mob) (Object) this);
    }
}
