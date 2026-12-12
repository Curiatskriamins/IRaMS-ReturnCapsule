package com.curiats.iramskr.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Locale;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.Capability;

public final class SlashBladeLock {

    private static Class<?> bladeStateClass;
    private static Field bladeStateField;
    private static Method targetMethod;
    private static Method clearMethod;
    private static boolean resolved;


    public static boolean isHoldingBlade(Player player) {
        return player != null && isBladeItem(player.getMainHandItem());
    }

    public static boolean hasBlade(Player player) {
        if (player == null) {
            return false;
        }
        if (isHoldingBlade(player)) {
            return true;
        }
        for (ItemStack stack : player.getInventory().items) {
            if (isBladeItem(stack)) {
                return true;
            }
        }
        return isBladeItem(player.getOffhandItem());
    }

    private static boolean isBladeItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        resolve();
        if (bladeStateField != null) {
            try {
                Object capability = bladeStateField.get(null);
                var optional = stack.getCapability((Capability) capability);
                if (optional.orElse(null) != null) {
                    return true;
                }
            } catch (Throwable ignored) {
            }
        }
        String type = stack.getItem().getClass().getName().toLowerCase(Locale.ROOT);
        if (type.contains("slashblade") || type.contains("slash_blade")) {
            return true;
        }
        ResourceLocation id =
                ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) {
            return false;
        }
        String namespace = id.getNamespace().toLowerCase(Locale.ROOT);
        return namespace.equals("slashblade")
                || namespace.equals("slashblade_addon")
                || namespace.equals("tcpl")
                || namespace.contains("slashblade");
    }

    public static boolean isLockedOn(Player player) {
        if (player == null) {
            return false;
        }
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty() || !stack.getItem().getClass().getName()
                .equals("mods.flammpfeil.slashblade.item.ItemSlashBlade")) {
            return false;
        }
        resolve();
        if (bladeStateField == null) {
            return false;
        }
        try {
            Object capability = bladeStateField.get(null);
            var optional = stack.getCapability((Capability) capability);
            Object state = optional.orElse(null);
            if (state == null) {
                return false;
            }
            Object value = targetMethod.invoke(state, player.level());
            return value instanceof Entity entity && entity.isAlive() && !entity.isRemoved();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void resolve() {
        if (resolved) {
            return;
        }
        resolved = true;
        try {
            Class<?> item = Class.forName("mods.flammpfeil.slashblade.item.ItemSlashBlade");
            bladeStateField = item.getField("BLADESTATE");
            bladeStateClass = Class.forName(
                    "mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState");
            targetMethod = bladeStateClass.getMethod("getTargetEntity", Level.class);
            clearMethod = bladeStateClass.getMethod("setTargetEntityId", int.class);
        } catch (Throwable ignored) {
            bladeStateField = null;
            bladeStateClass = null;
            targetMethod = null;
            clearMethod = null;
        }
    }

    public static void clearTargetIf(Player player, Entity target) {
        if (player == null || target == null) {
            return;
        }
        try {
            if (!isLockedOn(player)) {
                return;
            }
            Object state = state(player);
            if (state == null || targetMethod == null) {
                return;
            }
            Object current = targetMethod.invoke(state, player.level());
            if (current == target) {
                clearTarget(player);
            }
        } catch (Throwable ignored) {
        }
    }

    private static Object state(Player player) {
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            return null;
        }
        resolve();
        if (bladeStateField == null) {
            return null;
        }
        try {
            Object capability = bladeStateField.get(null);
            var optional = stack.getCapability((Capability) capability);
            return optional.orElse(null);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static void clearTarget(Player player) {
        if (player == null) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty() || !stack.getItem().getClass().getName()
                .equals("mods.flammpfeil.slashblade.item.ItemSlashBlade")) {
            return;
        }
        resolve();
        if (bladeStateField == null || clearMethod == null) {
            return;
        }
        try {
            Object capability = bladeStateField.get(null);
            var optional = stack.getCapability((Capability) capability);
            Object state = optional.orElse(null);
            if (state != null) {
                clearMethod.invoke(state, 0);
            }
        } catch (Throwable ignored) {
        }
    }

    private SlashBladeLock() {
    }
}
