package com.curiats.returncapsule.item;

import com.curiats.returncapsule.client.ClientTooltip;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class PolycrystallineMatrixCoreItem extends Item {
    public PolycrystallineMatrixCoreItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        Boolean shift = DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> ClientTooltip::isShiftDown);
        if (Boolean.TRUE.equals(shift)) {
            tooltip.add(Component.translatable("tooltip.returncapsule.polycrystalline_matrix_core.ability.header")
                    .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.returncapsule.polycrystalline_matrix_core.ability.0")
                    .withStyle(ChatFormatting.DARK_GRAY));
            tooltip.add(Component.translatable("tooltip.returncapsule.polycrystalline_matrix_core.ability.1")
                    .withStyle(ChatFormatting.DARK_GRAY));
            tooltip.add(Component.translatable("tooltip.returncapsule.polycrystalline_matrix_core.ability.2")
                    .withStyle(ChatFormatting.DARK_GRAY));
            tooltip.add(Component.translatable("tooltip.returncapsule.polycrystalline_matrix_core.ability.3")
                    .withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.returncapsule.polycrystalline_matrix_core.0")
                    .withStyle(ChatFormatting.DARK_GRAY));
            tooltip.add(Component.translatable("tooltip.returncapsule.polycrystalline_matrix_core.1")
                    .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.returncapsule.polycrystalline_matrix_core.2")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        if (!Boolean.TRUE.equals(shift)) {
            tooltip.add(Component.empty());
            tooltip.add(Component.translatable("tooltip.returncapsule.polycrystalline_matrix_core.records",
                    archiveCount(stack)).withStyle(ChatFormatting.DARK_AQUA));
            tooltip.add(Component.empty());
            tooltip.add(Component.translatable("tooltip.returncapsule.polycrystalline_matrix_core.shift")
                    .withStyle(ChatFormatting.DARK_GRAY));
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
