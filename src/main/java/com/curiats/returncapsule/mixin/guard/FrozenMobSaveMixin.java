package com.curiats.returncapsule.mixin.guard;
import com.curiats.returncapsule.guard.position.ForcedDisplacementGuard;


import com.curiats.returncapsule.guard.position.ForcedDisplacementGuard;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class FrozenMobSaveMixin {
    @Inject(method = "addAdditionalSaveData", at = @At("HEAD"))
    private void returncapsule$unfreezeBeforeSave(CompoundTag tag, CallbackInfo info) {
        Mob self = (Mob) (Object) this;
        if (!ForcedDisplacementGuard.isFrozen(self) || !self.isNoAi()) {
            return;
        }
        self.setNoAi(false);
        tag.putBoolean("returncapsule_temp_unfrozen", true);
    }

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void returncapsule$refreezeAfterSave(CompoundTag tag, CallbackInfo info) {
        Mob self = (Mob) (Object) this;
        if (!tag.getBoolean("returncapsule_temp_unfrozen")) {
            return;
        }
        tag.remove("returncapsule_temp_unfrozen");
        self.setNoAi(true);
    }
}
