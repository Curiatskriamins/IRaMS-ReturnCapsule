package com.curiats.returncapsule.event;

import com.curiats.returncapsule.ReturnCapsuleMod;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Once per in-game day: an accounting gap grants sixty seconds of invulnerability, a chat notice and a red subtitle
 * countdown. Only the subtitle is shown; the big title stays empty.
 */
@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DailyLastStand {

    private static final int DURATION_TICKS = 1200;

    private static final String TAG_LAST_DAY = "returncapsule_last_stand_day";

    private static final Map<UUID, Long> ACTIVE_UNTIL = new ConcurrentHashMap<>();

    private static final Map<UUID, Integer> LAST_SECOND = new ConcurrentHashMap<>();

    private static final Map<UUID, Float> LOCKED_HEALTH = new ConcurrentHashMap<>();

    public static boolean tryTrigger(ServerPlayer player) {
        long day = player.server.overworld().getDayTime() / 24000L;
        UUID id = player.getUUID();
        long used = player.getPersistentData().getLong(TAG_LAST_DAY);
        if (used == day) {
            return false;
        }
        player.getPersistentData().putLong(TAG_LAST_DAY, day);
        AdvancementGrants.grant(player, AdvancementGrants.RACE_AGAINST_TIME, "impossible");
        long now = player.level().getGameTime();
        ACTIVE_UNTIL.put(id, now + DURATION_TICKS);
        LAST_SECOND.put(id, DURATION_TICKS / 20);
        LOCKED_HEALTH.put(id, 1.0F);
        lockHealth(player, 1.0F);
        player.invulnerableTime = DURATION_TICKS;
        player.removeEffect(MobEffects.HARM);
        boolean hardcore = player.level().getLevelData().isHardcore();
        player.sendSystemMessage(Component.translatable(hardcore
                        ? "message.returncapsule.last_stand_triggered_hardcore"
                        : "message.returncapsule.last_stand_triggered")
                .withStyle(hardcore ? ChatFormatting.DARK_RED : ChatFormatting.RED));
        sendSecond(player, DURATION_TICKS / 20);
        ReturnCapsuleMod.LOGGER.info("[equipment] daily last stand triggered player={} hardcore={}",
                player.getName().getString(), hardcore);
        return true;
    }

    /** Only the subtitle is used, so the big title is sent as an empty component just to keep the subtitle visible. */
    private static void sendSecond(ServerPlayer player, int seconds) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(0, 25, 5));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.empty()));
        player.connection.send(new ClientboundSetSubtitleTextPacket(
                Component.literal(seconds + "s").withStyle(ChatFormatting.RED)));
    }

    public static boolean isActive(ServerPlayer player) {
        Long until = ACTIVE_UNTIL.get(player.getUUID());
        return until != null && player.level().getGameTime() <= until;
    }

    public static Float lockedHealth(ServerPlayer player) {
        return LOCKED_HEALTH.get(player.getUUID());
    }

    public static void lockHealth(ServerPlayer player, float health) {
        player.getEntityData().set(
                com.curiats.returncapsule.mixin.LivingEntityHealthAccessor.returncapsule$healthData(), health);
    }

    /** Stops a running countdown, e.g. when the wearer goes down or gets revived. */
    public static void cancel(ServerPlayer player) {
        ACTIVE_UNTIL.remove(player.getUUID());
        LAST_SECOND.remove(player.getUUID());
        LOCKED_HEALTH.remove(player.getUUID());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isActive(player)) {
            event.setAmount(0.0F);
            event.setCanceled(true);
            lockHealth(player, 1.0F);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onActiveDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isActive(player)) {
            event.setCanceled(true);
            lockHealth(player, 1.0F);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        long now = event.getServer().overworld().getGameTime();
        ACTIVE_UNTIL.entrySet().removeIf(entry -> {
            if (now >= entry.getValue()) {
                LAST_SECOND.remove(entry.getKey());
                LOCKED_HEALTH.remove(entry.getKey());
                return true;
            }
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
                return true;
            }
            // Keep the invulnerability window alive even if another system clears invulnerableTime.
            player.invulnerableTime = (int) Math.max(player.invulnerableTime,
                    Math.min(Integer.MAX_VALUE, entry.getValue() - now));
            lockHealth(player, 1.0F);
            int seconds = (int) Math.ceil((entry.getValue() - now) / 20.0D);
            Integer last = LAST_SECOND.get(entry.getKey());
            if (last == null || last != seconds) {
                LAST_SECOND.put(entry.getKey(), seconds);
                sendSecond(player, seconds);
            }
            return false;
        });
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (isActive(player)) {
            return;
        }
        UUID id = player.getUUID();
        ACTIVE_UNTIL.remove(id);
        LAST_SECOND.remove(id);
        LOCKED_HEALTH.remove(id);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        ACTIVE_UNTIL.remove(id);
        LAST_SECOND.remove(id);
        LOCKED_HEALTH.remove(id);
    }

    private DailyLastStand() {
    }
}
