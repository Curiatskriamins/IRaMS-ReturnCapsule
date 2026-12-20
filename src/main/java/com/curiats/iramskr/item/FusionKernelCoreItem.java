package com.curiats.iramskr.item;

import java.util.List;

import com.curiats.iramskr.client.ClientTooltip;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

public class FusionKernelCoreItem extends Item {
    public FusionKernelCoreItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.iramskr.fusion_kernel.0")
                .withStyle(style -> style.withColor(0xFFB800)));
        tooltip.add(Component.translatable("tooltip.iramskr.fusion_kernel.1")
                .withStyle(style -> style.withColor(0xFFB800)));
        tooltip.add(Component.empty());
        Boolean shift = DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> ClientTooltip::isShiftDown);
        if (Boolean.TRUE.equals(shift)) {
            tooltip.add(Component.translatable("tooltip.iramskr.fusion_kernel.ability.0")
                    .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.iramskr.fusion_kernel.ability.1")
                    .withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.iramskr.fusion_kernel.shift")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
