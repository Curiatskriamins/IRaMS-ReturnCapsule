package com.curiats.iramskr.util;

import com.curiats.iramskr.client.ClientTooltip;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public final class ItemTooltips {
    public static final String SHIFT_HINT = "tooltip.iramskr.shift";

    public static boolean isShiftDown() {
        return Boolean.TRUE.equals(DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> ClientTooltip::isShiftDown));
    }

    private ItemTooltips() {
    }
}
