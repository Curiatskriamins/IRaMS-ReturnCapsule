package com.curiats.returncapsule.guard;
import com.curiats.returncapsule.guard.GuardContextEvents;
import com.curiats.returncapsule.guard.context.ServerHurtContext;
import com.curiats.returncapsule.guard.context.ServerPacketContext;
import com.curiats.returncapsule.guard.context.ServerPlayerTickContext;
import com.curiats.returncapsule.guard.context.TickingContext;


import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.guard.context.ServerHurtContext;
import com.curiats.returncapsule.guard.context.ServerPacketContext;
import com.curiats.returncapsule.guard.context.ServerPlayerTickContext;
import com.curiats.returncapsule.guard.context.TickingContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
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
