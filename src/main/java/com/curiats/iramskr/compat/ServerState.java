package com.curiats.iramskr.compat;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.compat.tacz.TaczCatalog;
import com.curiats.iramskr.compat.tacz.TaczRifles;
import com.curiats.iramskr.entity.humanoid.HumanoidSquad;
import com.curiats.iramskr.entity.humanoid.HumanoidWeapons;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ServerState {
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ShockManager.clear();
        LrSupport.invalidate();
        TaczCatalog.invalidate();
        TaczRifles.invalidate();
        HumanoidWeapons.invalidate();
        HumanoidSquad.clear();
    }

    @SubscribeEvent
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        TaczCatalog.invalidate();
        TaczRifles.invalidate();
        LrSupport.invalidate();
        HumanoidWeapons.invalidate();
    }

    private ServerState() {
    }
}
