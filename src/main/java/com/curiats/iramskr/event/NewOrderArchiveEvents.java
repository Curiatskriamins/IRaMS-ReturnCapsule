package com.curiats.iramskr.event;

import java.util.UUID;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.util.NewOrderStorage;
import com.curiats.iramskr.util.PolycrystallineMatrixCore;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class NewOrderArchiveEvents {
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim instanceof ServerPlayer player) {
            PolycrystallineMatrixCore.clear(player);
            return;
        }
        if (event.isCanceled() || victim.level().isClientSide) {
            return;
        }
        ServerPlayer player = creditedPlayer(event);
        if (player == null || !NewOrderStorage.recordKill(player, victim)) {
            return;
        }
        player.getInventory().setChanged();
    }

    private static ServerPlayer creditedPlayer(LivingDeathEvent event) {
        Entity source = event.getSource().getEntity();
        if (source instanceof ServerPlayer player) {
            return player;
        }
        if (source == null || !NewOrderStorage.isSummon(source)) {
            return null;
        }
        UUID owner = NewOrderStorage.ownerOf(source);
        if (owner == null || !(source.level() instanceof ServerLevel level)) {
            return null;
        }
        return level.getServer() == null ? null
                : level.getServer().getPlayerList().getPlayer(owner);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PolycrystallineMatrixCore.clear(event.getEntity());
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        PolycrystallineMatrixCore.clear(event.getEntity());
        PolycrystallineMatrixCore.clear(event.getOriginal());
    }

    private NewOrderArchiveEvents() {
    }
}
