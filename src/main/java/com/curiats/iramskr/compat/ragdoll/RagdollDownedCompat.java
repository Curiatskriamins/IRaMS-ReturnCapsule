package com.curiats.iramskr.compat.ragdoll;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.ModList;

public final class RagdollDownedCompat {
    public static void suppressPending(ServerPlayer player) {
        if (ModList.get().isLoaded("ragdollifiedreactions")) {
            clear("com.raiiiden.ragdollifiedreactions.server.HitReactions", "PENDING", player);
            stopActive(player);
        }
        if (ModList.get().isLoaded("ragdollified")) {
            clear("com.raiiiden.ragdollified.PhysicsHooks", "PENDING_DEATHS", player);
        }
    }

    private static void stopActive(ServerPlayer player) {
        try {
            Class<?> type = Class.forName("com.raiiiden.ragdollifiedreactions.server.ServerRagdolls");
            Method isRagdolled = type.getMethod("isRagdolled", Player.class);
            if (!Boolean.TRUE.equals(isRagdolled.invoke(null, player))) {
                return;
            }
            Method end = type.getDeclaredMethod("end", ServerPlayer.class, boolean.class);
            end.setAccessible(true);
            end.invoke(null, player, false);
        } catch (Throwable ignored) {
        }
    }

    private static void clear(String className, String fieldName, ServerPlayer player) {
        try {
            Class<?> type = Class.forName(className);
            Field field = type.getDeclaredField(fieldName);
            field.setAccessible(true);
            Object value = field.get(null);
            if (value instanceof Map<?, ?> pending) {
                pending.remove(player);
                pending.remove(player.getId());
            }
        } catch (Throwable ignored) {
        }
    }

    private RagdollDownedCompat() {
    }
}
