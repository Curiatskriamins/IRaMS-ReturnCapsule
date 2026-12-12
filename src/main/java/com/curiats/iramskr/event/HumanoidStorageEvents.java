package com.curiats.iramskr.event;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.util.HumanoidStorage;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HumanoidStorageEvents {
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        HumanoidStorage.copy(event.getOriginal(), event.getEntity());
    }

    private HumanoidStorageEvents() {
    }
}
