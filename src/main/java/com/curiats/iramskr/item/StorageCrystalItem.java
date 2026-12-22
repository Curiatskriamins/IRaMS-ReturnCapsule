package com.curiats.iramskr.item;

import java.util.List;

import com.curiats.iramskr.util.NewOrderStorage;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class StorageCrystalItem extends Item {
    public StorageCrystalItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer server)) {
            return InteractionResultHolder.pass(stack);
        }
        if (NewOrderStorage.hasEntityNameTag(stack)
                && !NewOrderStorage.normalizeEntityName(stack)) {
            server.displayClientMessage(
                    Component.translatable("message.iramskr.new_order.summon_failed"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (NewOrderStorage.findActive(server) != null) {
            server.displayClientMessage(
                    Component.translatable("message.iramskr.new_order.busy"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!NewOrderStorage.canUse(stack)) {
            server.displayClientMessage(
                    Component.translatable("message.iramskr.crystal_damaged"), true);
            return InteractionResultHolder.fail(stack);
        }
        Vec3 position;
        HitResult picked = server.pick(8.0D, 1.0F, false);
        if (picked instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            position = hit.getLocation().add(0.0D, 0.1D, 0.0D);
        } else {
            position = server.getEyePosition().add(server.getViewVector(1.0F).scale(3.0D));
        }
        Entity summoned;
        if (NewOrderStorage.hasStoredData(stack)) {
            summoned = NewOrderStorage.hasStored(stack)
                    ? NewOrderStorage.summon(server, stack, position)
                    : null;
        } else {
            summoned = NewOrderStorage.summonRandom(server, position);
        }
        if (summoned == null) {
            server.displayClientMessage(
                    Component.translatable("message.iramskr.new_order.summon_failed"), true);
            return InteractionResultHolder.fail(stack);
        }
        stack.shrink(1);
        server.getInventory().setChanged();
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        Component stored = NewOrderStorage.storedDisplayName(stack);
        if (stored == null) {
            tooltip.add(Component.translatable("tooltip.iramskr.storage_crystal.stored",
                    Component.translatable("tooltip.iramskr.storage_crystal.random"))
                    .withStyle(ChatFormatting.DARK_AQUA));
        } else {
            tooltip.add(Component.translatable("tooltip.iramskr.storage_crystal.stored", stored)
                    .withStyle(ChatFormatting.DARK_AQUA));
        }
        if (stack.isDamaged()) {
            tooltip.add(Component.translatable("tooltip.iramskr.storage_crystal.durability",
                    stack.getMaxDamage() - stack.getDamageValue(), stack.getMaxDamage())
                    .withStyle(ChatFormatting.RED));
        }
        tooltip.add(Component.translatable("tooltip.iramskr.storage_crystal.special")
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!level.isClientSide && NewOrderStorage.hasEntityNameTag(stack)) {
            NewOrderStorage.normalizeEntityName(stack);
        }
    }
}
