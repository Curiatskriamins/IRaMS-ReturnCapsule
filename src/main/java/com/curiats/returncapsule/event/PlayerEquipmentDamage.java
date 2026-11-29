package com.curiats.returncapsule.event;

import com.curiats.returncapsule.Config;
import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.compat.PlayerEquipment;
import com.curiats.returncapsule.util.TrueDamage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The standard issue set's mitigation ladder.
 *
 * <p>It is called from two places with the same rules:</p>
 * <ul>
 * <li>the set health hook, <em>before</em> the converted hit is handed to {@code hurt}, so a burst of direct writes can
 *     never exceed the budget no matter what takes the hit over afterwards;</li>
 * <li>the hurt event, before armour, so an ordinary hit is reduced exactly like a converted write.</li>
 * </ul>
 *
 * <p>Ladder: low damage immunity, a four tick gate, flat reduction, a per hit ceiling, a per second ceiling, then last
 * stand. Maps are keyed by player and shared by both callers, so a converted write and a normal attack draw from the
 * same budget.</p>
 */
@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PlayerEquipmentDamage {

    private static final Map<UUID, Integer> LAST_HIT_TICK = new ConcurrentHashMap<>();

    private static final Map<UUID, Long> BUDGET_SECOND = new ConcurrentHashMap<>();

    private static final Map<UUID, Float> BUDGET_TAKEN = new ConcurrentHashMap<>();

    /** Tick on which a hit was already mitigated by the conversion path, so the damage event does not do it twice. */
    private static final Map<UUID, Integer> CONVERTED_TICK = new ConcurrentHashMap<>();

    private static final int GATE_TICKS = 4;

    private static final Map<UUID, Long> LANDED_SECOND = new ConcurrentHashMap<>();

    private static final Map<UUID, Float> LAST_HEALTH = new ConcurrentHashMap<>();

    private static final Map<UUID, String> LAST_SOURCE = new ConcurrentHashMap<>();

    private static final Map<UUID, net.minecraft.world.damagesource.DamageSource> LAST_DAMAGE_SOURCE =
            new ConcurrentHashMap<>();

    private static final Map<UUID, Float> EXPECTED_HURT_HEALTH = new ConcurrentHashMap<>();

    private static final Map<UUID, Integer> EXPECTED_HURT_TICK = new ConcurrentHashMap<>();

    private static final Map<UUID, Integer> PHASE_BAND = new ConcurrentHashMap<>();

    private static final int PHASE_INVULNERABLE_TICKS = 60;

    private static final Map<UUID, Float> LANDED_TOTAL = new ConcurrentHashMap<>();

    private static final java.util.concurrent.atomic.AtomicLong HITS = new java.util.concurrent.atomic.AtomicLong();

    public static void markConverted(ServerPlayer player) {
        CONVERTED_TICK.put(player.getUUID(), player.tickCount);
    }

    private static boolean wasConverted(ServerPlayer player) {
        Integer tick = CONVERTED_TICK.get(player.getUUID());
        return tick != null && tick == player.tickCount;
    }

    /** Damage the protection set deliberately cannot convert; the inhibitor treats it as a protection failure. */
    public static boolean isProtectionExcluded(net.minecraft.world.damagesource.DamageSource source) {
        return source.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)
                || source.is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD)
                || source.is(com.curiats.returncapsule.util.TrueDamage.CAPSULE_IMPACT)
                || source.is(com.curiats.returncapsule.util.TrueDamage.BOOM_IMPACT)
                || source.is(com.curiats.returncapsule.util.TrueDamage.STANDARD_ISSUE_BLADE)
                || source.is(com.curiats.returncapsule.util.TrueDamage.STANDARD_LOCK)
                || source.is(com.curiats.returncapsule.util.TrueDamage.STANDARD_REFLECT)
                || source.is(com.curiats.returncapsule.util.TrueDamage.STRUCTURAL_CORROSION);
    }

    /**
     * Applies the whole ladder to one hit.
     *
     * @return the damage that may still be dealt, or a negative value when the hit is fully absorbed
     */
    public static float mitigate(ServerPlayer player, float amount) {
        if (amount <= 0.0F) {
            return -1.0F;
        }
        if (amount < Config.EQUIPMENT_LOW_DAMAGE_IMMUNITY.get().floatValue()) {
            return -1.0F;
        }
        UUID id = player.getUUID();
        int tick = player.tickCount;
        Integer last = LAST_HIT_TICK.get(id);
        if (last != null && tick - last < GATE_TICKS) {
            return -1.0F;
        }
        LAST_HIT_TICK.put(id, tick);

        float maxHealth = player.getMaxHealth();
        float reduced = amount * (1.0F - Config.EQUIPMENT_DAMAGE_REDUCTION.get().floatValue());
        reduced = Math.min(reduced, maxHealth * Config.EQUIPMENT_HIT_CAP_FRACTION.get().floatValue());

        long gameTime = player.level().getGameTime();
        long second = gameTime / 20L;
        long known = BUDGET_SECOND.getOrDefault(id, Long.MIN_VALUE);
        float spent = known == second ? BUDGET_TAKEN.getOrDefault(id, 0.0F) : 0.0F;
        BUDGET_SECOND.put(id, second);
        float allowance = maxHealth * Config.EQUIPMENT_SECOND_CAP_FRACTION.get().floatValue() - spent;
        if (allowance <= 0.0F) {
            return -1.0F;
        }
        reduced = Math.min(reduced, allowance);
        BUDGET_TAKEN.put(id, spent + reduced);

        return reduced;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !Config.EQUIPMENT_SET_ENABLED.get()) {
            return;
        }
        if (!PlayerEquipment.wearingFullSet(player) || wasConverted(player)) {
            return;
        }
        if (event.getSource().is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)
                || event.getSource().is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD)) {
            // /kill and the void stay lethal regardless of the set.
            return;
        }
        if (event.getSource().is(TrueDamage.CAPSULE_IMPACT) || event.getSource().is(TrueDamage.BOOM_IMPACT)
                || event.getSource().is(TrueDamage.STANDARD_ISSUE_BLADE)) {
            return;
        }
        float amount = event.getAmount();
        if (amount <= 0.0F) {
            return;
        }
        float reduced = mitigate(player, amount);
        if (HITS.incrementAndGet() % 100 == 1) {
            ReturnCapsuleMod.LOGGER.info("[equipment] hit {} -> {} (source={}, health={}, max={})",
                    amount, reduced, event.getSource().getMsgId(), player.getHealth(), player.getMaxHealth());
        }
        if (reduced < 0.0F) {
            event.setCanceled(true);
            return;
        }
        event.setAmount(reduced);
    }

    /**
     * Absolute backstop on the damage that finally lands.
     *
     * <p>The ladder above already caps a hit before armour, which is the balance-correct place. This second pass runs
     * after everything else and only enforces a hard ceiling on the landed number, so a path that somehow skipped the
     * ladder (or re-ran it) can never delete a player in one hit.</p>
     */
    @SubscribeEvent
    public static void logDeath(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ReturnCapsuleMod.LOGGER.info("[equipment] player died source={} health={} max={} abs={}",
                    event.getSource().getMsgId(), player.getHealth(), player.getMaxHealth(),
                    event.getSource().getEntity());
        }
    }

    @SubscribeEvent
    public static void trackSource(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            LAST_SOURCE.put(player.getUUID(), event.getSource().getMsgId());
            LAST_DAMAGE_SOURCE.put(player.getUUID(), event.getSource());
        }
    }

    /** Logs every health drop regardless of which path produced it, so a bypass cannot stay hidden. */
    @SubscribeEvent
    public static void watchHealth(TickEvent.PlayerTickEvent event) {
        if (!(event.player instanceof ServerPlayer player) || player.level().isClientSide) {
            return;
        }
        float last = LAST_HEALTH.getOrDefault(player.getUUID(), player.getMaxHealth());
        float now = player.getHealth();
        grantPhaseInvulnerability(player, now);
        if (now < last - 0.001F) {
            if (Config.ANCHOR_GUARD_DEBUG.get()) {
                ReturnCapsuleMod.LOGGER.info("[equipment] health -{} (lastSource={}, health={}, max={}, set={})",
                        last - now, LAST_SOURCE.getOrDefault(player.getUUID(), "none"), now, player.getMaxHealth(),
                        PlayerEquipment.wearingFullSet(player));
            }
            // Damage that bypassed the protection set is what the inhibitor converts into delayed regeneration.
            net.minecraft.world.damagesource.DamageSource source = LAST_DAMAGE_SOURCE.get(player.getUUID());
            if (source != null && ProtectionSets.isProtected(player)
                    && InhibitorRemains.isUnprotectedDamage(source)
                    && source.getEntity() instanceof net.minecraft.world.entity.LivingEntity attacker
                    && !(attacker instanceof net.minecraft.world.entity.player.Player)) {
                InhibitorRemains.onProtectionFailure(player, attacker, last - now);
            }
        }
        LAST_HEALTH.put(player.getUUID(), now);
    }

    /** Every ten percent of max health lost locks in a three second invulnerability window, once per band. */
    private static void grantPhaseInvulnerability(ServerPlayer player, float health) {
        float max = player.getMaxHealth();
        if (max <= 0.0F) {
            return;
        }
        UUID id = player.getUUID();
        if (health >= max - 0.01F) {
            PHASE_BAND.put(id, 0);
            return;
        }
        int band = (int) Math.floor((1.0F - health / max) * 10.0F);
        int known = PHASE_BAND.getOrDefault(id, 0);
        if (band > known && known < 10) {
            PHASE_BAND.put(id, Math.min(10, band));
            player.invulnerableTime = Math.max(player.invulnerableTime, PHASE_INVULNERABLE_TICKS);
            ReturnCapsuleMod.LOGGER.info("[equipment] phase invulnerability band={} health={}/{}",
                    band, health, max);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFinalDamage(net.minecraftforge.event.entity.living.LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !Config.EQUIPMENT_SET_ENABLED.get()) {
            return;
        }
        if (!PlayerEquipment.wearingFullSet(player)) {
            return;
        }
        if (Config.ANCHOR_GUARD_DEBUG.get()) {
            ReturnCapsuleMod.LOGGER.info("[equipment] landed {} (source={}, health={}, max={})",
                    event.getAmount(), event.getSource().getMsgId(), player.getHealth(), player.getMaxHealth());
        }
        UUID id = player.getUUID();
        boolean excluded = event.getSource().is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)
                || event.getSource().is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD)
                || event.getSource().is(TrueDamage.CAPSULE_IMPACT)
                || event.getSource().is(TrueDamage.BOOM_IMPACT)
                || event.getSource().is(TrueDamage.STANDARD_ISSUE_BLADE);
        if (excluded) {
            // Excluded paths are not capped, but their health drop still has to be accounted and recognised by the
            // set health hook, otherwise /kill and the capsule's true damage would be converted again.
            StandardLock.credit(player, event.getAmount());
            recordExpectedHurtWrite(player, event.getAmount());
            return;
        }
        float ceiling = player.getMaxHealth() * 0.5F;
        if (event.getAmount() > ceiling) {
            event.setAmount(ceiling);
        }
        // Hard per second ceiling on the damage that actually lands, whatever path produced it.
        long second = player.level().getGameTime() / 20L;
        Long known = LANDED_SECOND.get(id);
        float landed = known != null && known == second ? LANDED_TOTAL.getOrDefault(id, 0.0F) : 0.0F;
        LANDED_SECOND.put(id, second);
        float allowance = Math.max(0.0F, player.getMaxHealth() * 0.10F - landed);
        if (event.getAmount() > allowance) {
            event.setAmount(allowance);
        }
        LANDED_TOTAL.put(id, landed + Math.min(event.getAmount(), allowance));
        StandardLock.credit(player, event.getAmount());
        recordExpectedHurtWrite(player, event.getAmount());
    }

    /** Records the exact health vanilla is about to write, clamped the same way setHealth clamps it. */
    private static void recordExpectedHurtWrite(ServerPlayer player, float amount) {
        float expected = Math.max(0.0F, player.getHealth() - amount);
        EXPECTED_HURT_HEALTH.put(player.getUUID(), expected);
        EXPECTED_HURT_TICK.put(player.getUUID(), player.tickCount);
    }

    /** True only for the health write vanilla itself performs inside the hurt call we already mitigated. */
    public static boolean isExpectedHurtWrite(ServerPlayer player, float health) {
        Float expected = EXPECTED_HURT_HEALTH.get(player.getUUID());
        Integer tick = EXPECTED_HURT_TICK.get(player.getUUID());
        if (expected == null || tick == null || tick != player.tickCount) {
            return false;
        }
        EXPECTED_HURT_HEALTH.remove(player.getUUID());
        EXPECTED_HURT_TICK.remove(player.getUUID());
        return Math.abs(expected - health) <= 0.01F;
    }
    /** Clears a stale converted marker; called from the same tick as the write. */
    public static void clearConverted(ServerPlayer player) {
        CONVERTED_TICK.remove(player.getUUID());
    }

    public static void forget(ServerPlayer player) {
        UUID id = player.getUUID();
        LAST_HIT_TICK.remove(id);
        BUDGET_SECOND.remove(id);
        BUDGET_TAKEN.remove(id);
        CONVERTED_TICK.remove(id);
        EXPECTED_HURT_HEALTH.remove(id);
        EXPECTED_HURT_TICK.remove(id);
        PHASE_BAND.remove(id);
        LANDED_SECOND.remove(id);
        LANDED_TOTAL.remove(id);
        LAST_HEALTH.remove(id);
        LAST_SOURCE.remove(id);
        LAST_DAMAGE_SOURCE.remove(id);
    }

    private PlayerEquipmentDamage() {
    }
}
