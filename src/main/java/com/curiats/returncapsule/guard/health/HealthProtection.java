package com.curiats.returncapsule.guard.health;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.curiats.returncapsule.Config;
import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.compat.PlayerEquipment;
import com.curiats.returncapsule.guard.damage.DamageLock;
import com.curiats.returncapsule.guard.position.ForcedDisplacementGuard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HealthProtection {

    private static final UUID HEAL_SEAL = UUID.fromString("6f6d2d7c-6f8e-4f1a-9c5b-2d3e4f5a6b7c");

    private record Expected(float health, float maxHealth, long tick) {
    }

    private static final Map<UUID, Expected> EXPECTED = new HashMap<>();
    private static final Map<UUID, Expected> WRITE_EXPECTED = new HashMap<>();
    private static final Map<UUID, Long> HEALED = new HashMap<>();

    public static void cancelExpected(ServerPlayer player) {
        EXPECTED.remove(player.getUUID());
        WRITE_EXPECTED.remove(player.getUUID());
    }

    public static void expect(ServerPlayer player, float amount) {
        if (!Config.EQUIPMENT_SET_ENABLED.get() || !PlayerEquipment.wearingFullSet(player)) {
            return;
        }
        Expected expected = new Expected(Math.max(0.0F, player.getHealth() - amount),
                player.getMaxHealth(), player.level().getGameTime());
        EXPECTED.put(player.getUUID(), expected);
        WRITE_EXPECTED.put(player.getUUID(), expected);
    }

    public static boolean isExpectedWrite(ServerPlayer player, float health) {
        Expected expected = WRITE_EXPECTED.remove(player.getUUID());
        if (expected == null) {
            return false;
        }
        boolean valid = expected.tick() == player.level().getGameTime()
                && Math.abs(expected.health() - health) <= 0.01F;
        if (!valid) {
            EXPECTED.remove(player.getUUID());
        }
        return valid;
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer player) {
            HEALED.put(player.getUUID(), player.level().getGameTime());
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        Long healed = HEALED.remove(player.getUUID());
        Expected expected = EXPECTED.remove(player.getUUID());
        if (expected == null || player.level().getGameTime() - expected.tick() > 1L
                || Math.abs(player.getMaxHealth() - expected.maxHealth()) > 0.01F) {
            return;
        }
        float delta = player.getHealth() - expected.health();
        if (delta < -0.01F) {
            ForcedDisplacementGuard.reflectDirect(player, -delta);
        } else if (delta > 1.0F && (healed == null || healed + 1L < player.level().getGameTime())) {
            DamageLock.lockFraction(player, player.level().getGameTime(), 0.25F, 200, HEAL_SEAL);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer player) {
            EXPECTED.remove(player.getUUID());
            WRITE_EXPECTED.remove(player.getUUID());
            HEALED.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            EXPECTED.remove(player.getUUID());
            WRITE_EXPECTED.remove(player.getUUID());
            HEALED.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            EXPECTED.remove(player.getUUID());
            WRITE_EXPECTED.remove(player.getUUID());
            HEALED.remove(player.getUUID());
        }
    }

    private HealthProtection() {
    }
}
