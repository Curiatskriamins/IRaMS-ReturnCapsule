package com.curiats.iramskr.guard.anchor;

import com.curiats.iramskr.Config;
import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.event.BrokenCrystalEvents;
import com.curiats.iramskr.mixin.LivingEntityHealthAccessor;
import com.curiats.iramskr.util.AnchorField;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AnchorGuardHealth {
    private static final ThreadLocal<Integer> APPLYING = ThreadLocal.withInitial(() -> 0);

    public static boolean enabled(ServerPlayer player) {
        return player.getInventory() != null && !player.isSpectator()
                && BrokenCrystalEvents.isNanState(player);
    }

    public static boolean isApplying() {
        return APPLYING.get() > 0;
    }

    public static void ensureState(ServerPlayer player) {
        if (isApplying()) {
            return;
        }
        boolean guarded = enabled(player);
        float health = player.getHealth();
        if (guarded) {
            if (!Float.isNaN(health) && !player.isDeadOrDying()) {
                apply(player, Float.NaN);
            }
        } else if (Float.isNaN(health)) {
            float max = player.getMaxHealth();
            apply(player, Float.isFinite(max) && max > 0.0F ? max : 20.0F);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        ensureState(player);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer player
                && enabled(player)) {
            event.setCanceled(true);
        }
    }

    private static void apply(ServerPlayer player, float health) {
        APPLYING.set(APPLYING.get() + 1);
        try {
            player.getEntityData().set(LivingEntityHealthAccessor.iramskr$healthData(), health);
        } finally {
            APPLYING.set(APPLYING.get() - 1);
        }
    }

    private AnchorGuardHealth() {
    }
}
