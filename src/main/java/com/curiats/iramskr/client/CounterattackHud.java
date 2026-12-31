package com.curiats.iramskr.client;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Shared heart rendering for the vanilla HUD and optional HUD replacements.
 *
 * The sheet uses vanilla icons.png UV slots; only the five filled heart kinds are
 * replaced while the counterattack state is active. CONTAINER and OverflowingBars'
 * ORANGE hearts keep their original rendering.
 */
public final class CounterattackHud {
    public static boolean renderHeart(GuiGraphics graphics, String typeName, int x, int y,
            boolean blink, boolean half, boolean hardcore) {
        return renderHeart(graphics, typeName, x, y, blink, half, hardcore, false);
    }

    public static boolean renderHeart(GuiGraphics graphics, String typeName, int x, int y,
            boolean blink, boolean half, boolean hardcore, boolean offsetZ) {
        if (!CounterattackClientState.isActive()) {
            return false;
        }
        int base;
        boolean canBlink;
        switch (typeName) {
            case "NORMAL" -> {
                base = 52;
                canBlink = true;
            }
            case "POISIONED", "POISONED" -> {
                base = 88;
                canBlink = true;
            }
            case "WITHERED" -> {
                base = 124;
                canBlink = true;
            }
            case "ABSORBING" -> {
                base = 160;
                canBlink = false;
            }
            case "FROZEN" -> {
                base = 178;
                canBlink = false;
            }
            default -> {
                return false;
            }
        }
        if (offsetZ) {
            // OverflowingBars lifts its hearts slightly to sit above the rest of the HUD.
            graphics.pose().translate(0.0F, 0.0F, 0.03F);
        }
        int u = base + (half ? 9 : 0) + (canBlink && blink ? 18 : 0);
        graphics.blit(CounterattackClientState.HUD_SHEET, x, y, u, hardcore ? 45 : 0, 9, 9);
        return true;
    }

    private CounterattackHud() {
    }
}
