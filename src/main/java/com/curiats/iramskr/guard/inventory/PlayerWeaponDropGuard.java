package com.curiats.iramskr.guard.inventory;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.compat.PlayerEquipment;
import com.curiats.iramskr.guard.context.TickingContext;
import com.curiats.iramskr.guard.position.ForcedDisplacementGuard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PlayerWeaponDropGuard {
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onItemJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ItemEntity item)
                || item.getItem().isEmpty()) {
            return;
        }
        Entity actor = TickingContext.current();
        if (!(actor instanceof LivingEntity living) || living instanceof Player) {
            return;
        }
        ItemStack dropped = item.getItem();
        for (Player player : event.getLevel().players()) {
            if (!(player instanceof ServerPlayer serverPlayer)
                    || (!ForcedDisplacementGuard.hasGuard(serverPlayer)
                        && !PlayerEquipment.wearingFullSet(serverPlayer))) {
                continue;
            }
            if (player.distanceToSqr(item) > 64.0D) {
                continue;
            }
            ItemStack main = player.getMainHandItem();
            ItemStack off = player.getOffhandItem();
            if (ItemStack.isSameItemSameTags(main, dropped) || ItemStack.isSameItemSameTags(off, dropped)) {
                event.setCanceled(true);
                return;
            }
        }
    }

    private PlayerWeaponDropGuard() {
    }
}
