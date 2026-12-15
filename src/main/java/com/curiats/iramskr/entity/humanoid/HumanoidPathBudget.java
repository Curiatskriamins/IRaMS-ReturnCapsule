package com.curiats.iramskr.entity.humanoid;

import com.curiats.iramskr.IramskrMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HumanoidPathBudget {
    private static final int PER_TICK = 16;

    private static int remaining = PER_TICK;

    public static boolean tryConsume() {
        if (remaining <= 0) {
            return false;
        }
        remaining--;
        return true;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            remaining = PER_TICK;
        }
    }

    private HumanoidPathBudget() {
    }
}
