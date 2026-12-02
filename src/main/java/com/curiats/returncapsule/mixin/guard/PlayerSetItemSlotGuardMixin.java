package com.curiats.returncapsule.mixin.guard;
import com.curiats.returncapsule.guard.context.TickingContext;
import com.curiats.returncapsule.guard.position.ForcedDisplacementGuard;


import com.curiats.returncapsule.compat.PlayerEquipment;
import com.curiats.returncapsule.entity.humanoid.NeutralHumanoid;
import com.curiats.returncapsule.guard.position.ForcedDisplacementGuard;
import com.curiats.returncapsule.guard.context.TickingContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerSetItemSlotGuardMixin {
    @Inject(method = "setItemSlot", at = @At("HEAD"), cancellable = true, require = 1)
    private void returncapsule$protectSetItemSlot(EquipmentSlot slot, ItemStack stack, CallbackInfo info) {
        if (!((Object) this instanceof ServerPlayer player) || !stack.isEmpty()) {
            return;
        }
        if (!ForcedDisplacementGuard.hasGuard(player) && !PlayerEquipment.wearingFullSet(player)) {
            return;
        }
        Entity actor = TickingContext.current();
        if (actor instanceof LivingEntity living && !(living instanceof Player)
                && !(living instanceof NeutralHumanoid)) {
            info.cancel();
        }
    }
}
