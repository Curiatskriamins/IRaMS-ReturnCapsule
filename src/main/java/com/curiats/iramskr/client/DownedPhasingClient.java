package com.curiats.iramskr.client;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.event.DownedState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DownedPhasingClient {

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        if (DownedState.isDowned(player)) {
            player.noPhysics = true;
            DownedState.resolveVerticalCollision(player);
        } else if (player.noPhysics && !player.isSpectator()) {
            player.noPhysics = false;
        }
    }

    private DownedPhasingClient() {
    }
}
