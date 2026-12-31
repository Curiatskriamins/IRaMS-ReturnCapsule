package com.curiats.iramskr.item;

import java.util.List;

import com.curiats.iramskr.util.ItemTooltips;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class CounterattackDeterminationItem extends Item {
    private static final String KEY = "tooltip.iramskr.counterattack_determination.";

    public CounterattackDeterminationItem(Properties properties) {
        super(properties.rarity(Rarity.EPIC));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (ItemTooltips.isShiftDown()) {
            tooltip.add(highlighted("detail.0"));
            tooltip.add(highlighted("detail.1"));
            tooltip.add(highlighted("detail.2"));
            return;
        }
        tooltip.add(description(0));
        tooltip.add(description(1));
        tooltip.add(Component.empty());
        tooltip.add(description(2));
        tooltip.add(Component.empty());
        tooltip.add(description(3));
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable(ItemTooltips.SHIFT_HINT).withStyle(ChatFormatting.DARK_GRAY));
    }

    private static Component description(int index) {
        return Component.translatable(KEY + "description." + index).withStyle(ChatFormatting.WHITE);
    }

    private static Component highlighted(String key) {
        String text = Component.translatable(KEY + key).getString();
        MutableComponent line = Component.empty();
        int start = 0;
        boolean emphasis = false;
        for (int index = 0; index < text.length(); index++) {
            if (text.charAt(index) != '*') {
                continue;
            }
            if (index > start) {
                line.append(Component.literal(text.substring(start, index))
                        .withStyle(emphasis
                                ? new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.ITALIC}
                                : new ChatFormatting[]{ChatFormatting.WHITE}));
            }
            emphasis = !emphasis;
            start = index + 1;
        }
        if (start < text.length()) {
            line.append(Component.literal(text.substring(start))
                    .withStyle(emphasis
                            ? new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.ITALIC}
                            : new ChatFormatting[]{ChatFormatting.WHITE}));
        }
        return line;
    }
}
