package com.curiats.iramskr.mixin;

import com.curiats.iramskr.client.CounterattackHud;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class GuiHeartMixin {
    @Inject(method = "renderHeart", at = @At("HEAD"), cancellable = true, require = 1)
    private void iramskr$renderCounterattackHeart(GuiGraphics graphics, @Coerce Object heartType,
            int x, int y, int yOffset, boolean blink, boolean half, CallbackInfo callback) {
        if (heartType instanceof Enum<?> type
                && CounterattackHud.renderHeart(graphics, type.name(), x, y, blink, half, yOffset != 0)) {
            callback.cancel();
        }
    }
}
