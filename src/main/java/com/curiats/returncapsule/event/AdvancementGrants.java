package com.curiats.returncapsule.event;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.compat.PlayerEquipment;
import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Code driven advancements: full set service and surviving into the daily last stand. */
@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AdvancementGrants {

    public static final ResourceLocation SIN_END = ReturnCapsuleMod.id("sin_end");

    public static final ResourceLocation RACE_AGAINST_TIME = ReturnCapsuleMod.id("race_against_time");

    private static final Set<UUID> GRANTED_SIN_END = new HashSet<>();

    private static final Set<UUID> WARNED_MISSING = new HashSet<>();

    /** @return true when the advancement existed and was awarded. */
    public static boolean grant(ServerPlayer player, ResourceLocation id, String criterion) {
        Advancement advancement = player.getServer().getAdvancements().getAdvancement(id);
        if (advancement == null) {
            if (WARNED_MISSING.add(player.getUUID())) {
                ReturnCapsuleMod.LOGGER.warn("[advancement] missing {} (is the data pack loaded?)", id);
            }
            return false;
        }
        player.getAdvancements().award(advancement, criterion);
        ReturnCapsuleMod.LOGGER.info("[advancement] granted {} to {}", id, player.getName().getString());
        return true;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        if (player.tickCount % 20 != 0 || !PlayerEquipment.wearingFullSet(player)) {
            return;
        }
        if (GRANTED_SIN_END.contains(player.getUUID())) {
            return;
        }
        if (grant(player, SIN_END, "impossible")) {
            GRANTED_SIN_END.add(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        GRANTED_SIN_END.remove(event.getEntity().getUUID());
        WARNED_MISSING.remove(event.getEntity().getUUID());
    }

    private AdvancementGrants() {
    }
}
