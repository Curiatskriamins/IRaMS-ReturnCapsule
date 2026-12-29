package com.curiats.iramskr.item;

import java.util.List;

import com.curiats.iramskr.util.ItemTooltips;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class PolycrystallineMatrixCoreItem extends Item {
    public PolycrystallineMatrixCoreItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (ItemTooltips.isShiftDown()) {
            tooltip.add(Component.translatable("tooltip.iramskr.polycrystalline_matrix_core.ability.0")
                    .withStyle(ChatFormatting.DARK_GRAY));
            tooltip.add(Component.translatable("tooltip.iramskr.polycrystalline_matrix_core.ability.1")
                    .withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.iramskr.polycrystalline_matrix_core.0")
                    .withStyle(ChatFormatting.DARK_GRAY));
            tooltip.add(Component.translatable("tooltip.iramskr.polycrystalline_matrix_core.1")
                    .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.iramskr.polycrystalline_matrix_core.2")
                    .withStyle(ChatFormatting.DARK_GRAY));
            tooltip.add(Component.empty());
            tooltip.add(Component.translatable(ItemTooltips.SHIFT_HINT)
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }

}
