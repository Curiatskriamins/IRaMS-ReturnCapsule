package com.curiats.iramskr.mixin;

import com.curiats.iramskr.client.CounterattackHud;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * OverflowingBars renders its own health bar from RenderGuiOverlayEvent, bypassing
 * Gui.renderHeart entirely. Its renderHeart(GuiGraphics, HeartType, x, y, blink, half,
 * hardcore) is the equivalent hook. The mixin is optional: it only applies when
 * OverflowingBars is installed, and ORANGE/CONTAINER keep OverflowingBars' own art.
 */
@Pseudo
@Mixin(targets = "fuzs.overflowingbars.client.handler.HealthBarRenderer", remap = false)
public abstract class OverflowingBarsHeartMixin {
    @Inject(method = "renderHeart", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void iramskr$renderCounterattackHeart(GuiGraphics graphics, @Coerce Object heartType,
            int x, int y, boolean blink, boolean half, boolean hardcore, CallbackInfo callback) {
        if (heartType instanceof Enum<?> type
                && CounterattackHud.renderHeart(graphics, type.name(), x, y, blink, half, hardcore, true)) {
            callback.cancel();
        }
    }
}
