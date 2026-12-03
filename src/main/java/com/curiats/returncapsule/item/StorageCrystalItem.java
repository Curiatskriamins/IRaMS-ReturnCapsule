package com.curiats.returncapsule.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class StorageCrystalItem extends Item {
    public StorageCrystalItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String name = com.curiats.returncapsule.util.NewOrderStorage.storedName(stack);
        if (name.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.returncapsule.storage_crystal.stored",
                    Component.translatable("tooltip.returncapsule.storage_crystal.random"))
                    .withStyle(ChatFormatting.DARK_AQUA));
        } else {
            tooltip.add(Component.translatable("tooltip.returncapsule.storage_crystal.stored", name)
                    .withStyle(ChatFormatting.DARK_AQUA));
        }
    }
}
