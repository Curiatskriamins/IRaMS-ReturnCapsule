package com.curiats.iramskr.client;

import com.curiats.iramskr.compat.PlayerEquipment;
import com.curiats.iramskr.item.HumanoidArmorItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SetTooltipEvents {
    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (!(event.getItemStack().getItem() instanceof HumanoidArmorItem)) {
            return;
        }
        if (event.getEntity() == null || !PlayerEquipment.wearingFullSet(event.getEntity())) {
            return;
        }
        event.getToolTip().add(Component.translatable("tooltip.iramskr.set_last_stand_1")
                .withStyle(ChatFormatting.DARK_RED));
        event.getToolTip().add(Component.translatable("tooltip.iramskr.set_last_stand_2")
                .withStyle(ChatFormatting.RED));
    }

    private SetTooltipEvents() {
    }
}
