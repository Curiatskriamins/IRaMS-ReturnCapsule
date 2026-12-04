package com.curiats.returncapsule.client;

import com.curiats.returncapsule.network.ModNetwork;
import com.curiats.returncapsule.registry.ModEffects;
import com.curiats.returncapsule.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = com.curiats.returncapsule.ReturnCapsuleMod.MODID,
        bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class OrderMarkControlClient {
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            return;
        }
        if (!(player.getVehicle() instanceof Mob mob)
                || !mob.hasEffect(ModEffects.ORDER_MARK.get())
                || !player.getMainHandItem().is(ModItems.NEW_ORDER.get())) {
            return;
        }
        net.minecraft.client.Options options = minecraft.options;
        float forward = (options.keyUp.isDown() ? 1.0F : 0.0F)
                - (options.keyDown.isDown() ? 1.0F : 0.0F);
        float strafe = (options.keyLeft.isDown() ? 1.0F : 0.0F)
                - (options.keyRight.isDown() ? 1.0F : 0.0F);
        ModNetwork.sendControlInput(mob.getId(), forward, strafe, options.keyJump.isDown());
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || event.getEntity() != player) {
            return;
        }
        if (player.getVehicle() instanceof Mob mob && mob.hasEffect(ModEffects.ORDER_MARK.get())) {
            event.setCanceled(true);
        }
    }

    private OrderMarkControlClient() {
    }
}
