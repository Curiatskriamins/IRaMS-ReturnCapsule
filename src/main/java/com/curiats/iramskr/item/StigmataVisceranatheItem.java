package com.curiats.iramskr.item;

import java.util.List;

import com.curiats.iramskr.client.ClientTooltip;
import com.curiats.iramskr.event.StigmataEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

public class StigmataVisceranatheItem extends Item {
    private static final int TOOLTIP_COLOR = 0xA80000;

    public StigmataVisceranatheItem(Properties properties) {
        super(properties.rarity(Rarity.EPIC).stacksTo(1).fireResistant());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.iramskr.stigmata_visceranathe.0")
                .withStyle(style -> style.withColor(TOOLTIP_COLOR)));
        tooltip.add(Component.translatable("tooltip.iramskr.stigmata_visceranathe.1")
                .withStyle(ChatFormatting.DARK_RED));
        Boolean shift = DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> ClientTooltip::isShiftDown);
        if (Boolean.TRUE.equals(shift)) {
            Integer hatred = DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> StigmataEvents::clientHatred);
            tooltip.add(Component.translatable("tooltip.iramskr.stigmata_visceranathe.hatred",
                    hatred == null ? 0 : hatred).withStyle(style -> style.withColor(TOOLTIP_COLOR)));
        } else {
            tooltip.add(Component.translatable("tooltip.iramskr.stigmata_visceranathe.shift")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
