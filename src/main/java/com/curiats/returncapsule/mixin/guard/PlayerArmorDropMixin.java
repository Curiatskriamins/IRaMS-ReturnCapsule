package com.curiats.returncapsule.mixin.guard;

import com.curiats.returncapsule.Config;
import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.compat.PlayerEquipment;
import com.curiats.returncapsule.entity.humanoid.NeutralHumanoid;
import com.curiats.returncapsule.guard.context.TickingContext;
import com.curiats.returncapsule.guard.position.ForcedDisplacementGuard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerArmorDropMixin {

    @Inject(method = "drop(Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void returncapsule$protectArmorDrop(ItemStack stack, boolean dropAround,
            CallbackInfoReturnable<ItemEntity> info) {
        if (shouldBlock(stack)) {
            info.setReturnValue(null);
        }
    }

    @Inject(method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void returncapsule$protectArmorDropThreeArg(ItemStack stack, boolean dropAround, boolean traceItem,
            CallbackInfoReturnable<ItemEntity> info) {
        if (shouldBlock(stack)) {
            info.setReturnValue(null);
        }
    }

    private boolean shouldBlock(ItemStack stack) {
        if (!((Object) this instanceof ServerPlayer player)) {
            return false;
        }
        Entity actor = TickingContext.current();
        if (!(actor instanceof LivingEntity living) || living instanceof Player
                || living instanceof NeutralHumanoid) {
            return false;
        }
        boolean armor = stack.getItem() instanceof ArmorItem;
        if (!armor && !ForcedDisplacementGuard.hasGuard(player)
                && !PlayerEquipment.wearingFullSet(player)) {
            return false;
        }
        if (Config.anchorGuardDebug()) {
            ReturnCapsuleMod.LOGGER.warn("[guard] blocked forced drop {} by {} from {}",
                    stack.getItem(), living.getType(),
                    player.getGameProfile() == null ? "?" : player.getGameProfile().getName());
        }
        return true;
    }
}
