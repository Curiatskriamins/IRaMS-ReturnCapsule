package com.curiats.iramskr.mixin.guard;

import com.curiats.iramskr.registry.ModItems;
import com.curiats.iramskr.util.BoundLoadout;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class MobPickupGuardMixin {
    @Inject(method = "canHoldItem", at = @At("HEAD"), cancellable = true)
    private void iramskr$refuseBound(ItemStack stack, CallbackInfoReturnable<Boolean> info) {
        if (BoundLoadout.isBound(stack) || stack.is(ModItems.STANDARD_STORAGE_ANCHOR.get())) {
            info.setReturnValue(false);
        }
    }
}
