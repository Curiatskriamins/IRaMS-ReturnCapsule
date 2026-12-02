package com.curiats.returncapsule.guard.inventory;
import com.curiats.returncapsule.guard.context.TickingContext;
import com.curiats.returncapsule.guard.inventory.PlayerArmorGuard;
import com.curiats.returncapsule.guard.position.ForcedDisplacementGuard;


import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.entity.humanoid.NeutralHumanoid;
import com.curiats.returncapsule.guard.context.TickingContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PlayerArmorGuard {
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || event.getSlot().getType() != EquipmentSlot.Type.ARMOR) {
            return;
        }
        ItemStack from = event.getFrom();
        if (from.isEmpty() || !event.getTo().isEmpty()) {
            return;
        }
        if (!ForcedDisplacementGuard.hasGuard(player) || !wasFullSetWith(player, event.getSlot(), from)) {
            return;
        }
        Entity actor = TickingContext.current();
        if (!(actor instanceof LivingEntity living) || living instanceof Player
                || living instanceof NeutralHumanoid) {
            return;
        }
        player.setItemSlot(event.getSlot(), from.copy());
        if (com.curiats.returncapsule.Config.anchorGuardDebug()) {
            ReturnCapsuleMod.LOGGER.info("[guard] restored armor {} stripped by {}",
                    from.getItem(), living.getType());
        }
    }

    private static boolean wasFullSetWith(ServerPlayer player, EquipmentSlot changed, ItemStack replaced) {
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            Item item = (slot == changed ? replaced : player.getItemBySlot(slot)).getItem();
            if (!(item instanceof com.curiats.returncapsule.item.HumanoidArmorItem)) {
                return false;
            }
        }
        return true;
    }

    private PlayerArmorGuard() {
    }
}
