package com.curiats.iramskr.compat.leaningornot;

import java.lang.reflect.Field;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

public final class LeaningOrNotState {
    private static final String DATA = "com.raiiiden.leaningornot.client.ClientLeaningData";

    private static volatile boolean resolved;
    private static Field isLeaning;

    public static boolean isLeaning(Player player) {
        if (player != Minecraft.getInstance().player) {
            return false;
        }
        if (!resolve()) {
            return false;
        }
        try {
            return isLeaning.getBoolean(null);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return false;
        }
    }

    private static boolean resolve() {
        if (resolved) {
            return isLeaning != null;
        }
        synchronized (LeaningOrNotState.class) {
            if (!resolved) {
                resolved = true;
                try {
                    isLeaning = Class.forName(DATA).getField("isLeaning");
                } catch (ReflectiveOperationException | RuntimeException exception) {
                    isLeaning = null;
                }
            }
            return isLeaning != null;
        }
    }

    private LeaningOrNotState() {
    }
}
