package com.curiats.returncapsule.mixin.guard;

import com.curiats.returncapsule.compat.PlayerEquipment;
import com.curiats.returncapsule.entity.humanoid.NeutralHumanoid;
import com.curiats.returncapsule.guard.context.TickingContext;
import com.curiats.returncapsule.guard.position.ForcedDisplacementGuard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerAddItemGuardMixin {

    @Inject(method = "addItem(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"),
            cancellable = true, require = 1)
    private void returncapsule$guardForcedAddItem(ItemStack stack, CallbackInfoReturnable<Boolean> info) {
        if (!((Object) this instanceof ServerPlayer player) || !(stack.getItem() instanceof ArmorItem)) {
            return;
        }
        Entity actor = TickingContext.current();
        if (!(actor instanceof LivingEntity living) || living instanceof Player
                || living instanceof NeutralHumanoid) {
            return;
        }
        if (ForcedDisplacementGuard.hasGuard(player) || PlayerEquipment.wearingFullSet(player)) {
            info.setReturnValue(false);
        }
    }
}
