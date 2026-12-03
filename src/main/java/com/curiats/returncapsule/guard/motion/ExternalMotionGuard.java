package com.curiats.returncapsule.guard.motion;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.compat.PlayerEquipment;
import com.curiats.returncapsule.guard.context.TickingContext;
import com.curiats.returncapsule.guard.position.ForcedDisplacementGuard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ExternalMotionGuard {

    private static final Map<UUID, Vec3> LAST = new HashMap<>();

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player.level().isClientSide) {
            return;
        }
        if (ForcedDisplacementGuard.hasGuard(player) || PlayerEquipment.wearingFullSet(player)) {
            LAST.put(player.getUUID(), player.getDeltaMovement());
        } else {
            LAST.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || LAST.isEmpty()) {
            return;
        }
        for (net.minecraft.server.level.ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
                Vec3 previous = LAST.get(player.getUUID());
                if (previous == null) {
                    continue;
                }
                Vec3 current = player.getDeltaMovement();
                if (current.distanceToSqr(previous) <= 0.0001D) {
                    continue;
                }
                TickingContext.enter(player);
                try {
                    player.setDeltaMovement(previous);
                    player.hurtMarked = false;
                } finally {
                    TickingContext.exit();
                }
        }
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onDeath(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            LAST.remove(player.getUUID());
        }
    }

    private ExternalMotionGuard() {
    }
}
