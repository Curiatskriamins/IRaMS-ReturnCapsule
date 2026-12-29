package com.curiats.iramskr.item;

import com.curiats.iramskr.event.CDCHOEvents;
import com.curiats.iramskr.util.ItemTooltips;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CDCHO extends Item {
    private static final int ORANGE = 0xFF7A00;

    private static final Map<UUID, Long> LAST_USE = new ConcurrentHashMap<>();

    public CDCHO(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        boolean shift = ItemTooltips.isShiftDown();
        Style style = Style.EMPTY.withColor(ORANGE);
        if (shift) {
            tooltip.add(Component.translatable("tooltip.iramskr.cdcho.ability.0").withStyle(style));
            tooltip.add(Component.translatable("tooltip.iramskr.cdcho.ability.1").withStyle(style));
        } else {
            tooltip.add(Component.translatable("tooltip.iramskr.cdcho.0").withStyle(style));
            tooltip.add(Component.translatable("tooltip.iramskr.cdcho.1").withStyle(style));
            tooltip.add(Component.translatable("tooltip.iramskr.cdcho.2").withStyle(style));
            tooltip.add(Component.empty());
            tooltip.add(Component.translatable(ItemTooltips.SHIFT_HINT).withStyle(style));
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer server) || hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.pass(stack);
        }
        trigger(server);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getPlayer() instanceof ServerPlayer server)) {
            return InteractionResult.PASS;
        }
        trigger(server);
        return InteractionResult.SUCCESS;
    }

    private static void trigger(ServerPlayer player) {
        long now = player.level().getGameTime();
        Long last = LAST_USE.put(player.getUUID(), now);
        if (last != null && last == now) {
            return;
        }
        if (player.getServer() != null) {
            CDCHOEvents.purge(player.getServer(), player);
        }
    }
}
