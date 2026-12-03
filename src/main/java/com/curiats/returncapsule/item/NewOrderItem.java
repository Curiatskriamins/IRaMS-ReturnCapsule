package com.curiats.returncapsule.item;

import com.curiats.returncapsule.client.ClientTooltip;
import com.curiats.returncapsule.guard.conversion.ConversionGuard;
import com.curiats.returncapsule.util.NewOrderStorage;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class NewOrderItem extends Item {
    public NewOrderItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        Boolean shift = DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> ClientTooltip::isShiftDown);
        if (Boolean.TRUE.equals(shift)) {
            tooltip.add(Component.translatable("tooltip.returncapsule.new_order.ability.0")
                    .withStyle(ChatFormatting.WHITE));
            tooltip.add(Component.translatable("tooltip.returncapsule.new_order.ability.1")
                    .withStyle(ChatFormatting.WHITE));
            tooltip.add(Component.translatable("tooltip.returncapsule.new_order.ability.2")
                    .withStyle(ChatFormatting.WHITE));
            tooltip.add(Component.translatable("tooltip.returncapsule.new_order.ability.3")
                    .withStyle(ChatFormatting.WHITE));
            tooltip.add(Component.translatable("tooltip.returncapsule.new_order.ability.4")
                    .withStyle(ChatFormatting.WHITE));
        } else {
            tooltip.add(Component.translatable("tooltip.returncapsule.new_order.0")
                    .withStyle(ChatFormatting.WHITE));
            tooltip.add(Component.translatable("tooltip.returncapsule.new_order.1")
                    .withStyle(ChatFormatting.WHITE));
            tooltip.add(Component.empty());
            tooltip.add(Component.translatable("tooltip.returncapsule.new_order.shift")
                    .withStyle(ChatFormatting.WHITE));
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer server)) {
            return InteractionResultHolder.pass(held);
        }
        ItemStack crystal = NewOrderStorage.randomCrystal(server);
        if (crystal.isEmpty()) {
            server.displayClientMessage(Component.translatable("message.returncapsule.new_order.empty"), true);
            return InteractionResultHolder.fail(held);
        }
        Vec3 position;
        HitResult picked = server.pick(8.0D, 1.0F, false);
        if (picked instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            position = hit.getLocation().add(0.0D, 0.1D, 0.0D);
        } else {
            position = server.getEyePosition().add(server.getViewVector(1.0F).scale(3.0D));
        }
        Entity summoned = NewOrderStorage.hasStored(crystal)
                ? NewOrderStorage.summon(server, crystal, position)
                : NewOrderStorage.summonRandom(server, position);
        if (summoned == null) {
            server.displayClientMessage(Component.translatable("message.returncapsule.new_order.busy"), true);
            return InteractionResultHolder.fail(held);
        }
        crystal.shrink(1);
        server.getInventory().setChanged();
        return InteractionResultHolder.success(held);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target,
                                                  InteractionHand hand) {
        if (!(player instanceof ServerPlayer server) || target instanceof Player) {
            return InteractionResult.PASS;
        }
        if (com.curiats.returncapsule.util.Pets.isPet(target)) {
            return InteractionResult.FAIL;
        }
        ItemStack crystal = NewOrderStorage.createCrystal(target);
        if (crystal.isEmpty()) {
            server.displayClientMessage(Component.translatable("message.returncapsule.new_order.failed"), true);
            return InteractionResult.FAIL;
        }
        if (!server.getInventory().add(crystal)) {
            server.drop(crystal, false);
        }
        NewOrderStorage.clearActive(server, target.getUUID());
        final LivingEntity captured = target;
        ConversionGuard.runBypassed(captured::discard);
        return InteractionResult.SUCCESS;
    }
}
