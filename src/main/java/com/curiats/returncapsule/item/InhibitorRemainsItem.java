package com.curiats.returncapsule.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Inhibitor remains: an aggressive accessory. It can sit in any Curios slot when Curios is installed and still works
 * from the inventory otherwise; carrying several copies never stacks the effect.
 */
public class InhibitorRemainsItem extends Item {

    public InhibitorRemainsItem(Item.Properties properties) {
        super(properties.rarity(Rarity.EPIC).stacksTo(1).fireResistant());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.returncapsule.inhibitor_remains.1")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("tooltip.returncapsule.inhibitor_remains.2")
                .withStyle(ChatFormatting.RED, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("tooltip.returncapsule.inhibitor_remains.3")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
