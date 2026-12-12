package com.curiats.iramskr.mixin.guard;

import com.curiats.iramskr.event.InhibitorRemains;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class FrozenMobSaveMixin {
    @Inject(method = "addAdditionalSaveData", at = @At("HEAD"))
    private void iramskr$unfreezeBeforeSave(CompoundTag tag, CallbackInfo info) {
        Mob self = (Mob) (Object) this;
        if (!InhibitorRemains.isFrozen(self) || !self.isNoAi()) {
            return;
        }
        self.setNoAi(false);
        tag.putBoolean("iramskr_temp_unfrozen", true);
    }

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void iramskr$refreezeAfterSave(CompoundTag tag, CallbackInfo info) {
        Mob self = (Mob) (Object) this;
        if (!tag.getBoolean("iramskr_temp_unfrozen")) {
            return;
        }
        tag.remove("iramskr_temp_unfrozen");
        self.setNoAi(true);
    }
}
