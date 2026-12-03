package com.curiats.returncapsule.util;

import com.curiats.returncapsule.registry.ModItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PolycrystallineMatrixCore {
    private static final Map<UUID, Long> CURIO_TICK = new ConcurrentHashMap<>();

    public static void noteCurio(Player player) {
        CURIO_TICK.put(player.getUUID(), player.level().getGameTime());
    }

    public static void clear(Player player) {
        CURIO_TICK.remove(player.getUUID());
    }

    public static net.minecraft.world.item.ItemStack findActiveStack(Player player) {
        if (player == null) {
            return net.minecraft.world.item.ItemStack.EMPTY;
        }
        for (net.minecraft.world.item.ItemStack stack : player.getInventory().items) {
            if (stack.is(ModItems.POLYCRYSTALLINE_MATRIX_CORE.get())) {
                return stack;
            }
        }
        net.minecraft.world.item.ItemStack offhand = player.getOffhandItem();
        if (offhand.is(ModItems.POLYCRYSTALLINE_MATRIX_CORE.get())) {
            return offhand;
        }
        return com.curiats.returncapsule.compat.CuriosBridge.findEquipped(player,
                ModItems.POLYCRYSTALLINE_MATRIX_CORE.get());
    }

    public static boolean isActive(Player player) {
        if (player == null) {
            return false;
        }
        Long tick = CURIO_TICK.get(player.getUUID());
        long now = player.level().getGameTime();
        if (tick != null && now >= tick && now - tick <= 2L) {
            return true;
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(ModItems.POLYCRYSTALLINE_MATRIX_CORE.get())) {
                return true;
            }
        }
        return player.getOffhandItem().is(ModItems.POLYCRYSTALLINE_MATRIX_CORE.get());
    }

    private PolycrystallineMatrixCore() {
    }
}
