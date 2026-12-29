package com.curiats.iramskr.guard.damage;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import com.curiats.iramskr.Config;
import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.compat.GuardBypass;
import com.curiats.iramskr.compat.PlayerEquipment;
import com.curiats.iramskr.event.InhibitorRemains;
import com.curiats.iramskr.event.ProtectionSets;
import com.curiats.iramskr.event.StandardLock;
import com.curiats.iramskr.event.StigmataEvents;
import com.curiats.iramskr.guard.health.HealthProtection;
import com.curiats.iramskr.guard.position.ForcedDisplacementGuard;
import com.curiats.iramskr.util.TrueDamage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PlayerEquipmentDamage {
    private static final Map<UUID, Integer> LAST_HIT_TICK = new ConcurrentHashMap<>();

    private static final Map<UUID, Long> BUDGET_SECOND = new ConcurrentHashMap<>();

    private static final Map<UUID, Float> BUDGET_TAKEN = new ConcurrentHashMap<>();

    private static final int GATE_TICKS = 4;

    private static final Map<UUID, Long> LANDED_SECOND = new ConcurrentHashMap<>();

    private static final Map<UUID, Float> LAST_HEALTH = new ConcurrentHashMap<>();

    private static final Map<UUID, String> LAST_SOURCE = new ConcurrentHashMap<>();

    private static final Map<UUID, DamageSource> LAST_DAMAGE_SOURCE =
            new ConcurrentHashMap<>();

    private static final Map<UUID, Integer> PHASE_BAND = new ConcurrentHashMap<>();

    private static final int PHASE_INVULNERABLE_TICKS = 60;

    private static final float BASE_REDUCTION = 0.05F;

    private static final float LOW_HEALTH_REDUCTION = 0.55F;

    private static final Map<UUID, Float> LANDED_TOTAL = new ConcurrentHashMap<>();

    private static final AtomicLong HITS = new AtomicLong();

    public static boolean isProtectionExcluded(DamageSource source) {
        return source.is(DamageTypes.GENERIC_KILL)
                || source.is(DamageTypes.FELL_OUT_OF_WORLD)
                || source.is(TrueDamage.CAPSULE_IMPACT)
                || source.is(TrueDamage.BOOM_IMPACT)
                || source.is(TrueDamage.STANDARD_ISSUE_BLADE)
                || source.is(TrueDamage.STANDARD_LOCK)
                || source.is(TrueDamage.STANDARD_REFLECT)
                || source.is(TrueDamage.IRAMS)
                || source.is(TrueDamage.STRUCTURAL_CORROSION);
    }

    public static DamageSource lastSource(ServerPlayer player) {
        return LAST_DAMAGE_SOURCE.get(player.getUUID());
    }

    public static boolean isLowDamageImmune(ServerPlayer player, DamageSource source,
            float amount) {
        return amount > 0.0F
                && amount < Config.EQUIPMENT_LOW_DAMAGE_IMMUNITY.get().floatValue()
                && Config.EQUIPMENT_SET_ENABLED.get()
                && PlayerEquipment.wearingFullSet(player)
                && !isProtectionExcluded(source)
                && !GuardBypass.isBypassed(source);
    }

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
        float healthFraction = maxHealth <= 0.0F ? 1.0F : player.getHealth() / maxHealth;
        float missing = 1.0F - healthFraction;
        float reduction = BASE_REDUCTION + (LOW_HEALTH_REDUCTION - BASE_REDUCTION) * missing;
        float reduced = amount * (1.0F - reduction);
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
        if (event.isCanceled()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || !Config.EQUIPMENT_SET_ENABLED.get()) {
            return;
        }
        if (!PlayerEquipment.wearingFullSet(player)) {
            return;
        }
        if (isProtectionExcluded(event.getSource())) {
            return;
        }
        float amount = event.getAmount();
        if (amount <= 0.0F) {
            return;
        }
        float reduced = mitigate(player, amount);
        if (HITS.incrementAndGet() % 100 == 1) {
            }
        if (reduced < 0.0F) {
            event.setCanceled(true);
            return;
        }
        event.setAmount(reduced);
    }

    @SubscribeEvent
    public static void logDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            }
    }

    @SubscribeEvent
    public static void trackSource(LivingHurtEvent event) {
        if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer player) {
            LAST_SOURCE.put(player.getUUID(), event.getSource().getMsgId());
            LAST_DAMAGE_SOURCE.put(player.getUUID(), event.getSource());
        }
    }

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
                }

            DamageSource source = LAST_DAMAGE_SOURCE.get(player.getUUID());
            if (source != null && ProtectionSets.isProtected(player)
                    && InhibitorRemains.isUnprotectedDamage(source)
                    && source.getEntity() instanceof LivingEntity attacker
                    && !(attacker instanceof Player)) {
                InhibitorRemains.onProtectionFailure(player, attacker, last - now);
            }
            if (source != null && (ProtectionSets.isProtected(player) || InhibitorRemains.isActive(player))
                    && source.getEntity() instanceof LivingEntity attacker
                    && !(attacker instanceof Player)) {
                if (!GuardBypass.isBypassed(source)) {
                    ForcedDisplacementGuard
                            .reflectDirect(player, last - now);
                }
            }
        }
        LAST_HEALTH.put(player.getUUID(), now);
    }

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
            }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFinalDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !Config.EQUIPMENT_SET_ENABLED.get()) {
            return;
        }
        if (!PlayerEquipment.wearingFullSet(player)) {
            return;
        }
        if (Config.ANCHOR_GUARD_DEBUG.get()) {
            }
        UUID id = player.getUUID();
        boolean excluded = isProtectionExcluded(event.getSource());
        if (excluded) {
            float amount = StigmataEvents.amplifyFinalDamage(player, event);
            amount = InhibitorRemains.capSingleHit(player, amount);
            amount = InhibitorRemains.applyPerSecondCap(player, amount);
            event.setAmount(amount);
            StandardLock.credit(player, amount);
            HealthProtection.expect(player, amount);
            return;
        }
        float ceiling = player.getMaxHealth() * 0.5F;
        if (event.getAmount() > ceiling) {
            event.setAmount(ceiling);
        }

        long second = player.level().getGameTime() / 20L;
        Long known = LANDED_SECOND.get(id);
        float landed = known != null && known == second ? LANDED_TOTAL.getOrDefault(id, 0.0F) : 0.0F;
        LANDED_SECOND.put(id, second);
        float allowance = Math.max(0.0F, player.getMaxHealth() * 0.10F - landed);
        if (event.getAmount() > allowance) {
            event.setAmount(allowance);
        }
        LANDED_TOTAL.put(id, landed + Math.min(event.getAmount(), allowance));
        float amount = StigmataEvents.amplifyFinalDamage(player, event);
        amount = InhibitorRemains.capSingleHit(player, amount);
        amount = InhibitorRemains.applyPerSecondCap(player, amount);
        event.setAmount(amount);
        StandardLock.credit(player, amount);
        HealthProtection.expect(player, amount);
    }

    public static void forget(ServerPlayer player) {
        UUID id = player.getUUID();
        LAST_HIT_TICK.remove(id);
        BUDGET_SECOND.remove(id);
        BUDGET_TAKEN.remove(id);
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
