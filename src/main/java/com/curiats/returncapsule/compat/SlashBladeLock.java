package com.curiats.returncapsule.compat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class SlashBladeLock {

    private static Class<?> bladeStateClass;
    private static Field bladeStateField;
    private static Method targetMethod;
    private static boolean resolved;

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
            var optional = stack.getCapability((net.minecraftforge.common.capabilities.Capability) capability);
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
            targetMethod = bladeStateClass.getMethod("getTargetEntity", net.minecraft.world.level.Level.class);
        } catch (Throwable ignored) {
            bladeStateField = null;
            bladeStateClass = null;
            targetMethod = null;
        }
    }

    private SlashBladeLock() {
    }
}
