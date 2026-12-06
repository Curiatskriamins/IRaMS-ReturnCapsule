package com.curiats.returncapsule.client;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.registry.ModEffects;
import com.curiats.returncapsule.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientFreezeDrones {
    private static final int DRONE_COUNT = 20;

    private static final int DRONE_INTERVAL = 2;

    private static final Map<Integer, Integer> REMAINING = new HashMap<>();

    private static final Map<Integer, Long> NEXT_SPAWN = new HashMap<>();

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            REMAINING.clear();
            NEXT_SPAWN.clear();
            return;
        }
        if (ClientParticles.spikeSprites == null && minecraft.player != null) {
            level.addParticle(ModParticles.SPIKE.get(),
                    minecraft.player.getX(), minecraft.player.getY() + 1.0D, minecraft.player.getZ(),
                    0.0D, 0.0D, 0.0D);
        }
        if (ClientParticles.spikeSprites == null) {
            return;
        }
        Set<Integer> now = new HashSet<>();
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity living) || !living.isAlive()
                    || !living.hasEffect(ModEffects.INHIBITED.get())) {
                continue;
            }
            int id = living.getId();
            now.add(id);
            int remaining = REMAINING.getOrDefault(id, 0);
            if (remaining <= 0) {
                if (REMAINING.containsKey(id)) {
                    continue;
                }
                remaining = DRONE_COUNT;
            }
            long next = NEXT_SPAWN.getOrDefault(id, 0L);
            if (level.getGameTime() < next) {
                REMAINING.put(id, remaining);
                continue;
            }
            Player origin = originFor(minecraft, living);
            Vec3 start = origin == null
                    ? living.position().add(0.0D, living.getBbHeight() * 0.5D, 0.0D)
                    : origin.getEyePosition().add(origin.getLookAngle().scale(-0.3D));
            double baseAngle = level.random.nextDouble() * Math.PI * 2.0D;
            minecraft.particleEngine.add(new SpikeParticle(level, start.x, start.y, start.z, id,
                    baseAngle, ClientParticles.spikeSprites));
            remaining--;
            REMAINING.put(id, remaining);
            NEXT_SPAWN.put(id, level.getGameTime() + DRONE_INTERVAL);
        }
        REMAINING.keySet().retainAll(now);
        NEXT_SPAWN.keySet().retainAll(now);
    }

    private static Player originFor(Minecraft minecraft, LivingEntity target) {
        LocalPlayer local = minecraft.player;
        if (local != null && local.level() == target.level() && local.distanceToSqr(target) <= 96.0D * 96.0D) {
            return local;
        }
        Player best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Player player : target.level().players()) {
            double distance = player.distanceToSqr(target);
            if (distance < bestDistance) {
                best = player;
                bestDistance = distance;
            }
        }
        return best;
    }

    private ClientFreezeDrones() {
    }
}
