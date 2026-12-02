package com.curiats.returncapsule.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class PolycrystallineMatrixCoreItem extends Item {
    public PolycrystallineMatrixCoreItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.returncapsule.polycrystalline_matrix_core.0").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.returncapsule.polycrystalline_matrix_core.1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.returncapsule.polycrystalline_matrix_core.2").withStyle(ChatFormatting.DARK_GRAY));
        int archiveCount = archiveCount(stack);
        if (archiveCount > 0) {
            tooltip.add(Component.translatable("tooltip.returncapsule.polycrystalline_matrix_core.records",
                    archiveCount).withStyle(ChatFormatting.DARK_AQUA));
        }
    }

    private static int archiveCount(ItemStack stack) {
        net.minecraft.nbt.CompoundTag tag = stack.getTag();
        if (tag == null) {
            return 0;
        }
        return tag.getList(com.curiats.returncapsule.event.PolycrystallineMatrixCoreEvents.TAG_RECORDS,
                net.minecraft.nbt.Tag.TAG_COMPOUND).size();
    }
}
