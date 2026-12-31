package com.curiats.iramskr.event;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.compat.CurioAccess;
import com.curiats.iramskr.guard.damage.DamageBypass;
import com.curiats.iramskr.guard.health.DirectHealthWriteGuard;
import com.curiats.iramskr.guard.health.HealthProtection;
import com.curiats.iramskr.mixin.LivingEntityHealthAccessor;
import com.curiats.iramskr.network.ModNetwork;
import com.curiats.iramskr.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CounterattackDeterminationEvents {
    private static final long ACCUMULATION_TIMEOUT_TICKS = 1200L;

    private static final int ATTACKER_MEMORY_TICKS = 100;

    private static final double MAX_ACCUMULATION = Math.sqrt(Float.MAX_VALUE);

    private static final Map<UUID, Long> CURIO_TICK = new ConcurrentHashMap<>();

    private static final Map<UUID, Accumulation> ACCUMULATION = new ConcurrentHashMap<>();

    private static final Map<UUID, RememberedAttacker> LAST_ATTACKER = new ConcurrentHashMap<>();

    /**
     * Ticks until which the client should show the counterattack hearts. Refreshed by
     * every absorbed hit and by every actual retaliation, including the legacy
     * set-reflection and direct-reflection paths.
     */
    private static final Map<UUID, Long> HUD_ACTIVE_UNTIL = new ConcurrentHashMap<>();

    private static final class Accumulation {
        private double total;
        private long lastTick;
    }

    private record RememberedAttacker(UUID attacker, long tick) {
    }

    public static void noteCurio(Player player) {
        if (player instanceof ServerPlayer server) {
            CURIO_TICK.put(server.getUUID(), server.level().getGameTime());
        }
    }

    public static boolean isEquipped(Player player) {
        if (!(player instanceof ServerPlayer server) || server.level().isClientSide) {
            return false;
        }
        long now = server.level().getGameTime();
        Long noted = CURIO_TICK.get(server.getUUID());
        if (noted != null && now >= noted && now - noted <= 2L) {
            return true;
        }
        return CurioAccess.isEquipped(server, ModItems.COUNTERATTACK_DETERMINATION.get());
    }

    public static boolean isForcedDeath(DamageSource source) {
        return source.is(DamageTypes.GENERIC_KILL);
    }

    public static boolean isTrueDamage(DamageSource source) {
        return source.is(DamageTypeTags.BYPASSES_ARMOR);
    }

    public static boolean isQualifyingDamage(DamageSource source) {
        return isForcedDeath(source) || isTrueDamage(source);
    }

    public static boolean wouldAbsorb(ServerPlayer player, DamageSource source) {
        if (source == null || !isQualifyingDamage(source) || !isEquipped(player)) {
            return false;
        }
        return resolveSourceEnemy(source, player) != null
                || (isForcedDeath(source) && recentEnemy(player) != null);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingHurtEvent event) {
        if (event.isCanceled() || event.getEntity().level().isClientSide
                || !(event.getEntity() instanceof ServerPlayer player) || !isEquipped(player)) {
            return;
        }
        DamageSource source = event.getSource();
        boolean forced = isForcedDeath(source);
        LivingEntity attacker = resolveSourceEnemy(source, player);
        if (attacker == null && forced) {
            attacker = recentEnemy(player);
        }
        if (attacker == null) {
            return;
        }
        remember(player, attacker);
        if (!forced && !isTrueDamage(source)) {
            return;
        }
        float amount = forced ? forcedDeathAmount(player) : event.getAmount();
        if (!(amount > 0.0F) || !Float.isFinite(amount)) {
            return;
        }
        event.setCanceled(true);
        event.setAmount(0.0F);
        absorb(player, attacker, amount);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || event.getEntity().level().isClientSide
                || !(event.getEntity() instanceof ServerPlayer player) || !isEquipped(player)
                || !isForcedDeath(event.getSource())) {
            return;
        }
        LivingEntity attacker = resolveSourceEnemy(event.getSource(), player);
        if (attacker == null) {
            attacker = recentEnemy(player);
        }
        if (attacker == null) {
            return;
        }
        float health = player.getHealth();
        float amount = health > 0.0F && Float.isFinite(health) ? health : forcedDeathAmount(player);
        event.setCanceled(true);
        if (health <= 0.0F) {
            restoreAfterForcedDeath(player);
        }
        absorb(player, attacker, amount);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        long now = player.level().getGameTime();
        UUID id = player.getUUID();
        Accumulation state = ACCUMULATION.get(id);
        if (state != null && (now - state.lastTick >= ACCUMULATION_TIMEOUT_TICKS || !isEquipped(player))) {
            clearPool(player);
        }
        Long activeUntil = HUD_ACTIVE_UNTIL.get(id);
        if (activeUntil != null && (now >= activeUntil || !isEquipped(player))) {
            if (HUD_ACTIVE_UNTIL.remove(id) != null) {
                ModNetwork.sendCounterattackState(player, false);
            }
        }
        RememberedAttacker remembered = LAST_ATTACKER.get(id);
        if (remembered != null && now - remembered.tick() > ATTACKER_MEMORY_TICKS) {
            LAST_ATTACKER.remove(id);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            clearState(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        CURIO_TICK.remove(id);
        ACCUMULATION.remove(id);
        LAST_ATTACKER.remove(id);
        HUD_ACTIVE_UNTIL.remove(id);
    }

    public static boolean absorbDirect(ServerPlayer player, float loss) {
        if (!(loss > 0.0F) || !Float.isFinite(loss) || !isEquipped(player)) {
            return false;
        }
        LivingEntity attacker = recentEnemy(player);
        if (attacker == null) {
            return false;
        }
        absorb(player, attacker, loss);
        return true;
    }

    public static void dealCounterattack(ServerPlayer player, LivingEntity attacker, float amount) {
        if (!(amount > 0.0F) || !Float.isFinite(amount) || attacker == null || attacker == player
                || !attacker.isAlive() || attacker.isRemoved() || !isEquipped(player)
                || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        attacker.invulnerableTime = 0;
        DamageBypass.apply(level, player, attacker, amount);
        markActivity(player);
        if (attacker.isAlive() && attacker.getHealth() > attacker.getMaxHealth()) {
            attacker.setHealth(attacker.getMaxHealth());
        }
    }

    private static void absorb(ServerPlayer player, LivingEntity attacker, float amount) {
        long now = player.level().getGameTime();
        Accumulation state = ACCUMULATION.computeIfAbsent(player.getUUID(), key -> new Accumulation());
        if (state.total > 0.0D && now - state.lastTick >= ACCUMULATION_TIMEOUT_TICKS) {
            state.total = 0.0D;
        }
        state.total = Math.min(MAX_ACCUMULATION, state.total + amount);
        state.lastTick = now;
        markActivity(player);
        double retaliation = state.total * state.total;
        float damage = retaliation >= Float.MAX_VALUE ? Float.MAX_VALUE : (float) retaliation;
        if (damage > 0.0F && Float.isFinite(damage)) {
            dealCounterattack(player, attacker, damage);
        }
    }

    private static void markActivity(ServerPlayer player) {
        long until = player.level().getGameTime() + ACCUMULATION_TIMEOUT_TICKS;
        Long previous = HUD_ACTIVE_UNTIL.put(player.getUUID(), until);
        if (previous == null) {
            ModNetwork.sendCounterattackState(player, true);
        }
    }

    private static void clearPool(ServerPlayer player) {
        UUID id = player.getUUID();
        ACCUMULATION.remove(id);
        LAST_ATTACKER.remove(id);
    }

    private static void clearState(ServerPlayer player) {
        clearPool(player);
        if (HUD_ACTIVE_UNTIL.remove(player.getUUID()) != null) {
            ModNetwork.sendCounterattackState(player, false);
        }
    }

    private static void remember(ServerPlayer player, LivingEntity attacker) {
        LAST_ATTACKER.put(player.getUUID(),
                new RememberedAttacker(attacker.getUUID(), player.level().getGameTime()));
    }

    private static LivingEntity recentEnemy(ServerPlayer player) {
        UUID id = player.getUUID();
        long now = player.level().getGameTime();
        RememberedAttacker remembered = LAST_ATTACKER.get(id);
        if (remembered != null) {
            if (now - remembered.tick() > ATTACKER_MEMORY_TICKS) {
                LAST_ATTACKER.remove(id);
            } else if (player.level() instanceof ServerLevel level) {
                Entity entity = level.getEntity(remembered.attacker());
                if (entity instanceof LivingEntity living && isEnemy(player, living)) {
                    return living;
                }
            }
        }
        LivingEntity last = player.getLastHurtByMob();
        if (last != null && player.tickCount - player.getLastHurtByMobTimestamp() <= ATTACKER_MEMORY_TICKS
                && isEnemy(player, last)) {
            return last;
        }
        return null;
    }

    private static LivingEntity resolveSourceEnemy(DamageSource source, ServerPlayer player) {
        Entity direct = source.getDirectEntity();
        Entity causing = source.getEntity();
        for (Entity candidate : new Entity[]{causing, direct}) {
            if (candidate instanceof LivingEntity living && isEnemy(player, living)) {
                return living;
            }
        }
        return null;
    }

    private static boolean isEnemy(ServerPlayer player, LivingEntity attacker) {
        return attacker != null && attacker != player && !(attacker instanceof Player)
                && attacker.isAlive() && !attacker.isRemoved();
    }

    private static float forcedDeathAmount(ServerPlayer player) {
        float health = player.getHealth();
        if (health > 0.0F && Float.isFinite(health)) {
            return health;
        }
        float max = player.getMaxHealth();
        return max > 0.0F && Float.isFinite(max) ? max : 1.0F;
    }

    private static void restoreAfterForcedDeath(ServerPlayer player) {
        HealthProtection.cancelExpected(player);
        float max = player.getMaxHealth();
        float health = max > 0.0F && Float.isFinite(max) ? max : 1.0F;
        DirectHealthWriteGuard.enter();
        try {
            player.getEntityData().set(LivingEntityHealthAccessor.iramskr$healthData(), health);
        } finally {
            DirectHealthWriteGuard.exit();
        }
    }

    private CounterattackDeterminationEvents() {
    }
}
