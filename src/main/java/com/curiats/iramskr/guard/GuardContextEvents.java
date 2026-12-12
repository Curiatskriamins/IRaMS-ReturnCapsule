package com.curiats.iramskr.guard;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.guard.context.ServerHurtContext;
import com.curiats.iramskr.guard.context.ServerPacketContext;
import com.curiats.iramskr.guard.context.ServerPlayerTickContext;
import com.curiats.iramskr.guard.context.TickingContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GuardContextEvents {
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            ServerPacketContext.reset();
            ServerHurtContext.reset();
            ServerPlayerTickContext.reset();
            TickingContext.reset();
        }
    }

    private GuardContextEvents() {
    }
}
