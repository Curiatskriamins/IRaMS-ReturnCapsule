package com.curiats.returncapsule.client;

import com.curiats.returncapsule.Config;
import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.compat.SlashBladeLock;
import com.curiats.returncapsule.util.PolycrystallineMatrixCore;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, value = Dist.CLIENT,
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
