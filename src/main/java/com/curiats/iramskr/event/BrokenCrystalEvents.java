package com.curiats.iramskr.event;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.compat.CurioAccess;
import com.curiats.iramskr.guard.motion.VelocityGuard;
import com.curiats.iramskr.guard.health.DirectHealthWriteGuard;
import com.curiats.iramskr.mixin.LivingEntityHealthAccessor;
import com.curiats.iramskr.network.ModNetwork;
import com.curiats.iramskr.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BrokenCrystalEvents {
    private static final Map<UUID, Long> CURIO_TICK = new ConcurrentHashMap<>();

    private static final Set<UUID> NAN_STATE = ConcurrentHashMap.newKeySet();

    public static void noteCurio(Player player) {
        if (player != null) {
            CURIO_TICK.put(player.getUUID(), player.level().getGameTime());
        }
    }

    public static boolean isNanState(Player player) {
        return player != null && NAN_STATE.contains(player.getUUID());
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        UUID id = player.getUUID();
        long now = player.level().getGameTime();
        Long last = CURIO_TICK.get(id);
        boolean active = last != null && now >= last && now - last <= 2L;
        if (!active && !CurioAccess.isCuriosLoaded()) {
            active = CurioAccess.isCarried(player, ModItems.BROKEN_CRYSTAL.get());
        }
        if (last != null && now - last > 2L) {
            CURIO_TICK.remove(id);
        }
        boolean nan = NAN_STATE.contains(id);
        if (!active) {
            if (nan) {
                NAN_STATE.remove(id);
                setRawHealth(player, player.getMaxHealth());
            }
            return;
        }
        if (VelocityGuard.hasAnchor(player)) {
            return;
        }
        if (nan) {
            if (player.getRandom().nextFloat() < 0.05F) {
                NAN_STATE.remove(id);
                if (!DownedState.isDowned(player)) {
                    setRawHealth(player, player.getMaxHealth());
                    if (player.getRandom().nextFloat() < 0.5F) {
                        ModNetwork.invertBrokenCrystalTooltip(player);
                    }
                }
            }
            return;
        }
        if (player.getRandom().nextFloat() < 0.5F
                && player.getRandom().nextFloat() < 0.5F) {
            NAN_STATE.add(id);
            setRawHealth(player, Float.NaN);
        }
    }

    private static void setRawHealth(ServerPlayer player, float health) {
        DirectHealthWriteGuard.enter();
        try {
            player.getEntityData().set(LivingEntityHealthAccessor.iramskr$healthData(), health);
        } finally {
            DirectHealthWriteGuard.exit();
        }
    }

    private static void clear(Player player) {
        UUID id = player.getUUID();
        CURIO_TICK.remove(id);
        if (NAN_STATE.remove(id) && player instanceof ServerPlayer server) {
            setRawHealth(server, server.getMaxHealth());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            clear(player);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        clear(event.getOriginal());
        clear(event.getEntity());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CURIO_TICK.remove(player.getUUID());
            NAN_STATE.remove(player.getUUID());
        }
    }

    private BrokenCrystalEvents() {
    }
}
