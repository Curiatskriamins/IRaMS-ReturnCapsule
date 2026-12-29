package com.curiats.iramskr.item;

import java.util.List;

import com.curiats.iramskr.registry.ModEffects;
import com.curiats.iramskr.registry.ModItems;
import com.curiats.iramskr.util.ItemTooltips;
import com.curiats.iramskr.util.NewOrderControl;
import com.curiats.iramskr.util.NewOrderStorage;
import com.curiats.iramskr.util.Pets;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class NewOrderItem extends Item {
    public NewOrderItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (ItemTooltips.isShiftDown()) {
            tooltip.add(Component.translatable("tooltip.iramskr.new_order.ability.0")
                    .withStyle(ChatFormatting.WHITE));
            tooltip.add(Component.translatable("tooltip.iramskr.new_order.ability.1")
                    .withStyle(ChatFormatting.WHITE));
            tooltip.add(Component.translatable("tooltip.iramskr.new_order.ability.2")
                    .withStyle(ChatFormatting.WHITE));
        } else {
            tooltip.add(Component.translatable("tooltip.iramskr.new_order.0")
                    .withStyle(ChatFormatting.WHITE));
            tooltip.add(Component.translatable("tooltip.iramskr.new_order.1")
                    .withStyle(ChatFormatting.WHITE));
            tooltip.add(Component.empty());
            tooltip.add(Component.translatable(ItemTooltips.SHIFT_HINT)
                    .withStyle(ChatFormatting.WHITE));
        }
        int archiveCount = NewOrderStorage.archiveCount(stack);
        if (archiveCount > 0) {
            tooltip.add(Component.empty());
            tooltip.add(Component.translatable("tooltip.iramskr.new_order.archive",
                    archiveCount, NewOrderStorage.archiveDisplayNames(stack))
                    .withStyle(ChatFormatting.AQUA));
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer server)) {
            return InteractionResultHolder.pass(held);
        }
        if (NewOrderStorage.findActive(server) != null) {
            server.displayClientMessage(Component.translatable("message.iramskr.new_order.busy"), true);
            return InteractionResultHolder.fail(held);
        }
        Vec3 position = aimPosition(server);
        Mob aimed = aimedControllable(server);
        if (aimed != null) {
            if (server.getVehicle() == aimed) {
                NewOrderControl.dismount(server, aimed);
            } else {
                NewOrderControl.mount(server, aimed);
            }
            return InteractionResultHolder.success(held);
        }
        if (server.isShiftKeyDown()) {
            return summonArchive(server, held, position)
                    ? InteractionResultHolder.success(held)
                    : InteractionResultHolder.fail(held);
        }
        ItemStack crystal = NewOrderStorage.randomCrystal(server);
        if (crystal.isEmpty()) {
            return InteractionResultHolder.pass(held);
        }
        return release(server, held, crystal, position);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target,
                                                  InteractionHand hand) {
        if (target instanceof Player || NewOrderStorage.isExcluded(target.getType())) {
            return InteractionResult.PASS;
        }
        if (!(player instanceof ServerPlayer server)) {
            return InteractionResult.SUCCESS;
        }
        if (server.isShiftKeyDown()) {
            if (NewOrderStorage.findActive(server) != null) {
                server.displayClientMessage(
                        Component.translatable("message.iramskr.new_order.busy"), true);
                return InteractionResult.FAIL;
            }
            return summonArchive(server, stack, target.position()) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
        }
        if (target instanceof Mob mob
                && NewOrderControl.canControl(server, mob)) {
            if (server.getVehicle() == mob) {
                NewOrderControl.dismount(server, mob);
            } else {
                NewOrderControl.mount(server, mob);
            }
            return InteractionResult.SUCCESS;
        }
        if (Pets.isPet(target)) {
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    private static Mob aimedControllable(ServerPlayer server) {
        Vec3 eye = server.getEyePosition();
        Vec3 look = server.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(4.5D));
        AABB box = server.getBoundingBox()
                .expandTowards(look.scale(4.5D)).inflate(0.6D);
        for (Mob mob : server.level().getEntitiesOfClass(
                Mob.class, box,
                candidate -> candidate.hasEffect(ModEffects.ORDER_MARK.get()))) {
            if (mob.getBoundingBox().inflate(0.35D).clip(eye, end).isPresent()) {
                return mob;
            }
        }
        return null;
    }

    private static Vec3 aimPosition(ServerPlayer server) {
        HitResult picked = server.pick(8.0D, 1.0F, false);
        if (picked instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            return hit.getLocation().add(0.0D, 0.1D, 0.0D);
        }
        return server.getEyePosition().add(server.getViewVector(1.0F).scale(3.0D));
    }

    private static InteractionResultHolder<ItemStack> release(ServerPlayer server, ItemStack held,
                                                             ItemStack crystal, Vec3 position) {
        if (!NewOrderStorage.canUse(crystal)) {
            server.displayClientMessage(Component.translatable("message.iramskr.crystal_damaged"), true);
            return InteractionResultHolder.fail(held);
        }
        Entity summoned;
        if (NewOrderStorage.hasStoredData(crystal)) {
            summoned = NewOrderStorage.hasStored(crystal)
                    ? NewOrderStorage.summon(server, crystal, position)
                    : null;
        } else {
            summoned = NewOrderStorage.summonRandom(server, position);
        }
        if (summoned == null) {
            server.displayClientMessage(
                    Component.translatable("message.iramskr.new_order.summon_failed"), true);
            return InteractionResultHolder.fail(held);
        }
        crystal.shrink(1);
        server.getInventory().setChanged();
        return InteractionResultHolder.success(held);
    }

    private static boolean summonArchive(ServerPlayer server, ItemStack holder, Vec3 position) {
        CompoundTag record = NewOrderStorage.randomArchiveRecord(holder);
        if (record == null) {
            server.displayClientMessage(Component.translatable("message.iramskr.new_order.empty"), true);
            return false;
        }
        Entity summoned = NewOrderStorage.summonRecord(server, record, position);
        if (summoned == null) {
            server.displayClientMessage(
                    Component.translatable("message.iramskr.new_order.summon_failed"), true);
            return false;
        }
        return true;
    }
}
