package com.curiats.iramskr.mixin.guard;

import com.curiats.iramskr.compat.PlayerEquipment;
import com.curiats.iramskr.entity.humanoid.NeutralHumanoid;
import com.curiats.iramskr.guard.position.ForcedDisplacementGuard;
import com.curiats.iramskr.guard.context.TickingContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class PlayerWeaponSlotGuardMixin {
    @Inject(method = "setItemInHand", at = @At("HEAD"), cancellable = true, require = 1)
    private void iramskr$protectWeaponSlot(InteractionHand hand, ItemStack stack, CallbackInfo info) {
        if (shouldBlock(stack)) {
            info.cancel();
        }
    }

    private boolean shouldBlock(ItemStack stack) {
        if (!((Object) this instanceof ServerPlayer player) || !stack.isEmpty()) {
            return false;
        }
        if (!ForcedDisplacementGuard.hasGuard(player) && !PlayerEquipment.wearingFullSet(player)) {
            return false;
        }
        Entity actor = TickingContext.current();
        return actor instanceof LivingEntity living && !(living instanceof Player)
                && !(living instanceof NeutralHumanoid);
    }
}
