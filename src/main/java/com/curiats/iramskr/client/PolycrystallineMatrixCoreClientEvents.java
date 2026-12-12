package com.curiats.iramskr.client;

import com.curiats.iramskr.Config;
import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.compat.SlashBladeLock;
import com.curiats.iramskr.util.PolycrystallineMatrixCore;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PolycrystallineMatrixCoreClientEvents {
    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (!Config.POLYCRYSTAL_CAMERA_LOCK.get()) {
            return;
        }
        Entity camera = event.getCamera().getEntity();
        if (!(camera instanceof Player player) || !PolycrystallineMatrixCore.isActive(player)
                || !player.isShiftKeyDown()
                || SlashBladeLock.hasBlade(player)) {
            return;
        }
        float partial = (float) event.getPartialTick();
        event.setYaw(player.getViewYRot(partial));
        event.setPitch(player.getViewXRot(partial));
        event.setRoll(0.0F);
    }

    private PolycrystallineMatrixCoreClientEvents() {
    }
}
