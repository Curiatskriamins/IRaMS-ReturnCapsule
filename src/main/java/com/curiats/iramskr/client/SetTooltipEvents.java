package com.curiats.iramskr.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.curiats.iramskr.compat.PlayerEquipment;
import com.curiats.iramskr.item.BrokenCrystalTooltipData;
import com.curiats.iramskr.item.HumanoidArmorItem;
import com.curiats.iramskr.registry.ModItems;
import com.curiats.iramskr.util.ItemTooltips;
import com.mojang.datafixers.util.Either;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SetTooltipEvents {
    private static final String CURIO_SLOT_KEY = "curios.tooltip.slot";
    private static final String CURIO_LABEL_KEY = "curios.identifier.curio";

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        boolean brokenCrystal = stack.is(ModItems.BROKEN_CRYSTAL.get());
        boolean fallback = brokenCrystal && !BrokenCrystalTooltip.isCustomTooltipAvailable();
        if (brokenCrystal && !fallback) {
            replaceBrokenCrystalName(event.getToolTip(), stack);
        }
        if (isCurioStack(stack)) {
            applyCurioSlots(event.getToolTip(), fallback);
        }
        if (brokenCrystal) {
            return;
        }
        if (!(stack.getItem() instanceof HumanoidArmorItem)) {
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

    private static void replaceBrokenCrystalName(List<Component> tooltip, ItemStack stack) {
        String hoverName = stack.getHoverName().getString();
        int target = tooltip.isEmpty() ? -1 : 0;
        for (int index = 0; index < tooltip.size(); index++) {
            if (tooltip.get(index).getString().equals(hoverName)) {
                target = index;
                break;
            }
        }
        if (target >= 0) {
            tooltip.set(target, BrokenCrystalTooltip.nameLine());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onGatherTooltip(RenderTooltipEvent.GatherComponents event) {
        if (!event.getItemStack().is(ModItems.BROKEN_CRYSTAL.get())) {
            return;
        }
        List<Either<FormattedText, TooltipComponent>> elements = event.getTooltipElements();
        int customIndex = -1;
        for (int index = 0; index < elements.size(); index++) {
            if (elements.get(index).right().orElse(null) instanceof BrokenCrystalTooltipData) {
                customIndex = index;
                break;
            }
        }
        if (customIndex < 0) {
            return;
        }
        int labelIndex = -1;
        for (int index = customIndex + 1; index < elements.size(); index++) {
            Optional<FormattedText> left = elements.get(index).left();
            if (left.isPresent() && left.get() instanceof Component component && isCurioDisplayLine(component)) {
                labelIndex = index;
                break;
            }
        }
        if (labelIndex < 0) {
            return;
        }
        Either<FormattedText, TooltipComponent> custom = elements.remove(customIndex);
        elements.add(labelIndex, custom);
    }

    private static boolean isCurioStack(ItemStack stack) {
        return stack.is(ModItems.INHIBITOR_REMAINS.get())
                || stack.is(ModItems.POLYCRYSTALLINE_MATRIX_CORE.get())
                || stack.is(ModItems.FUSION_KERNEL.get())
                || stack.is(ModItems.STIGMATA_VISCERANATHE.get())
                || stack.is(ModItems.BROKEN_CRYSTAL.get())
                || stack.is(ModItems.COUNTERATTACK_DETERMINATION.get());
    }

    private static void applyCurioSlots(List<Component> tooltip, boolean fallback) {
        boolean shift = ItemTooltips.isShiftDown();
        if (shift && !fallback) {
            return;
        }
        List<Component> slotLines = new ArrayList<>();
        int insertIndex = -1;
        for (int index = tooltip.size() - 1; index >= 0; index--) {
            Component line = tooltip.get(index);
            if (!isCurioSlotLine(line)) {
                continue;
            }
            slotLines.add(0, line);
            insertIndex = index;
            tooltip.remove(index);
        }
        if (fallback) {
            BrokenCrystalTooltip.applyTextFallback(tooltip);
        }
        if (slotLines.isEmpty()) {
            return;
        }
        int target = Math.max(0, Math.min(insertIndex < 0 ? 1 : insertIndex, tooltip.size()));
        if (shift) {
            tooltip.addAll(target, slotLines);
        } else {
            Component label = Component.translatable(CURIO_SLOT_KEY).withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(" ").withStyle(ChatFormatting.GOLD))
                    .append(Component.translatable(CURIO_LABEL_KEY).withStyle(ChatFormatting.YELLOW));
            tooltip.add(target, label);
        }
    }

    private static boolean isCurioSlotLine(Component line) {
        return line.getContents() instanceof TranslatableContents contents
                && CURIO_SLOT_KEY.equals(contents.getKey());
    }

    private static boolean isCurioDisplayLine(Component line) {
        if (!(line.getContents() instanceof TranslatableContents contents)) {
            return false;
        }
        String key = contents.getKey();
        return CURIO_SLOT_KEY.equals(key) || CURIO_LABEL_KEY.equals(key);
    }

    private SetTooltipEvents() {
    }
}
