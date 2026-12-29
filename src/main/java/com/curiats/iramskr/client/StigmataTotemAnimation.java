package com.curiats.iramskr.client;

import com.curiats.iramskr.registry.ModItems;
import com.curiats.iramskr.registry.ModParticles;
import com.curiats.iramskr.IramskrMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.util.RandomSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class StigmataTotemAnimation {
    private static final int BURST_COUNT = 80;
    private static final int LOOP_DELAY_TICKS = 60;
    private static final int LOOP_COUNT = 12;

    private static int loopDelay;
    private static double loopX;
    private static double loopY;
    private static double loopZ;
    private static double loopHeight;

    public static void play() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        ItemStack icon = new ItemStack(ModItems.STIGMATA_VISCERANATHE.get());
        icon.getOrCreateTag().putInt("CustomModelData", 1);
        minecraft.gameRenderer.displayItemActivation(icon);
        spawnBurst(minecraft);
        loopX = minecraft.player.getX();
        loopY = minecraft.player.getY();
        loopZ = minecraft.player.getZ();
        loopHeight = minecraft.player.getBbHeight();
        loopDelay = LOOP_DELAY_TICKS;
        minecraft.getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.TOTEM_USE, 1.0F, 1.0F));
    }

    private static void spawnBurst(Minecraft minecraft) {
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            return;
        }
        RandomSource random = level.getRandom();
        for (int i = 0; i < BURST_COUNT; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double radius = 0.12D + random.nextDouble() * 0.35D;
            double x = minecraft.player.getX() + Math.cos(angle) * radius;
            double y = minecraft.player.getY()
                    + minecraft.player.getBbHeight() * (0.25D + random.nextDouble() * 0.55D);
            double z = minecraft.player.getZ() + Math.sin(angle) * radius;
            double speed = 0.08D + random.nextDouble() * 0.28D;
            level.addParticle(ModParticles.STIGMATA_TOTEM_BURST.get(), x, y, z,
                    Math.cos(angle) * speed, 0.16D + random.nextDouble() * 0.35D,
                    Math.sin(angle) * speed);
        }
    }

    private static void spawnSinking(Minecraft minecraft) {
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }
        RandomSource random = level.getRandom();
        for (int i = 0; i < LOOP_COUNT; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double radius = 0.25D + random.nextDouble() * 0.55D;
            double x = loopX + Math.cos(angle) * radius;
            double y = loopY + 0.2D + random.nextDouble() * loopHeight * 0.6D;
            double z = loopZ + Math.sin(angle) * radius;
            level.addParticle(ModParticles.STIGMATA_TOTEM_LOOP.get(), x, y, z,
                    (random.nextDouble() - 0.5D) * 0.015D,
                    -0.015D - random.nextDouble() * 0.02D,
                    (random.nextDouble() - 0.5D) * 0.015D);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || loopDelay <= 0) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            loopDelay = 0;
            return;
        }
        loopDelay--;
        if (loopDelay == 0) {
            spawnSinking(minecraft);
        }
    }

    private StigmataTotemAnimation() {
    }
}
