package com.curiats.returncapsule.event;

import com.curiats.returncapsule.Config;
import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.item.AdvancedDaggerItem;
import com.curiats.returncapsule.registry.ModEffects;
import com.curiats.returncapsule.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Independent damage ledger for the standard issue sword and advanced dagger.
 *
 * <p>It is armed only when the blade attack happened, the target was within reach, yet the target's health did not
 * move and the pursuit did not arm. From that point it starts at max health, accumulates weapon damage and ignores
 * healing; when the total reaches max health the target is killed through its own hurt/die path.</p>
 */
@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class IndependentDamageLedger {

    private static final long OBSERVE_TICKS = 1L;

    private static final long LEDGER_TTL = 600L;

    private static final long KILL_DELAY = 1L;

    private static final float NO_REACTION = 0.01F;

    private static final java.util.Set<ResourceLocation> EXEMPT_TYPES = java.util.Set.of(
            new ResourceLocation("minecraft", "armor_stand"));

    private record Observation(UUID target, ServerLevel level, Player attacker, float preHealth,
            float damage, long tick, int pursuitBefore) {
    }

    private record Ledger(float maxHealth, float accumulated, long lastHit,
            ResourceLocation dimension, EntityType<?> type) {
    }

    private record KillOrder(ServerLevel level, Player attacker, long tick) {
    }

    private static final Map<UUID, Observation> OBSERVATIONS = new HashMap<>();

    private static final Map<UUID, Ledger> LEDGERS = new HashMap<>();

    private static final Map<UUID, KillOrder> KILLS = new HashMap<>();

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (event.isCanceled()) {
            return;
        }
        Player player = event.getEntity();
        if (player.level().isClientSide || player.isCreative()
                || !(event.getTarget() instanceof LivingEntity target)
                || target instanceof Player || target.isDeadOrDying() || target.isInvulnerable()
                || !isEligibleWeapon(player.getMainHandItem())
                || !(player.level() instanceof ServerLevel level)
                || player.distanceToSqr(target) > 64.0D) {
            return;
        }
        ResourceLocation typeId = EntityType.getKey(target.getType());
        if (typeId != null && EXEMPT_TYPES.contains(typeId)) {
            return;
        }
        float maxHealth = target.getMaxHealth();
        if (!Float.isFinite(maxHealth) || maxHealth <= 0.0F) {
            return;
        }
        float damage = calculateDamage(player, target, player.getMainHandItem());
        if (damage <= 0.0F) {
            return;
        }
        UUID id = target.getUUID();
        if (LEDGERS.containsKey(id)) {
            addDamage(target, player, id, maxHealth, damage, level);
            return;
        }
        Observation previous = OBSERVATIONS.get(id);
        if (previous == null) {
            OBSERVATIONS.put(id, new Observation(id, level, player, target.getHealth(), damage,
                    level.getGameTime() + OBSERVE_TICKS, pursuitTag(target)));
        } else {
            OBSERVATIONS.put(id, new Observation(id, previous.level(), previous.attacker(), previous.preHealth(),
                    previous.damage() + damage, previous.tick(), previous.pursuitBefore()));
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        UUID id = event.getEntity().getUUID();
        OBSERVATIONS.remove(id);
        LEDGERS.remove(id);
        KILLS.remove(id);
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        UUID id = event.getEntity().getUUID();
        OBSERVATIONS.remove(id);
        LEDGERS.remove(id);
        KILLS.remove(id);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END
                || (OBSERVATIONS.isEmpty() && LEDGERS.isEmpty() && KILLS.isEmpty())) {
            return;
        }
        long now = event.getServer().overworld().getGameTime();
        evaluateObservations(now);
        LEDGERS.entrySet().removeIf(entry -> now - entry.getValue().lastHit() > LEDGER_TTL);

        List<UUID> kills = new ArrayList<>(KILLS.keySet());
        for (UUID id : kills) {
            KillOrder order = KILLS.get(id);
            if (order == null) {
                continue;
            }
            LivingEntity target = resolve(order.level(), id);
            if (target == null || target.isRemoved() || target.isDeadOrDying()) {
                KILLS.remove(id);
                LEDGERS.remove(id);
                OBSERVATIONS.remove(id);
                continue;
            }
            Ledger ledger = LEDGERS.get(id);
            if (ledger == null || ledger.accumulated() < ledger.maxHealth()) {
                KILLS.remove(id);
                continue;
            }
            if (now < order.tick()) {
                continue;
            }
            // Remove from the map before killing: death fires onDeath and must not modify an iterated map.
            KILLS.remove(id);
            LEDGERS.remove(id);
            OBSERVATIONS.remove(id);
            forceDeath(target, order.attacker());
            ReturnCapsuleMod.LOGGER.debug("[ledger] independent kill {} (max {})", target.getType(), ledger.maxHealth());
        }
    }

    private static void evaluateObservations(long now) {
        List<UUID> ids = new ArrayList<>(OBSERVATIONS.keySet());
        for (UUID id : ids) {
            Observation observation = OBSERVATIONS.get(id);
            if (observation == null || now < observation.tick()) {
                continue;
            }
            OBSERVATIONS.remove(id);
            LivingEntity target = resolve(observation.level(), id);
            if (target == null || target.isRemoved() || target.isDeadOrDying()) {
                continue;
            }
            if (pursuitTag(target) > observation.pursuitBefore()
                    || target.hasEffect(ModEffects.PURSUIT.get())) {
                continue; // pursuit armed: it owns this target
            }
            float delta = observation.preHealth() - target.getHealth();
            if (delta > NO_REACTION) {
                continue; // the ordinary health/death path reacted
            }
            float maxHealth = target.getMaxHealth();
            if (!Float.isFinite(maxHealth) || maxHealth <= 0.0F) {
                continue;
            }
            addDamage(target, observation.attacker(), id, maxHealth, observation.damage(), observation.level());
        }
    }

    private static void addDamage(LivingEntity target, Player player, UUID id, float maxHealth,
            float damage, ServerLevel level) {
        long now = level.getGameTime();
        Ledger ledger = LEDGERS.get(id);
        if (ledger == null || !ledger.type().equals(target.getType())
                || !ledger.dimension().equals(level.dimension().location())) {
            ledger = new Ledger(maxHealth, 0.0F, now, level.dimension().location(), target.getType());
        }
        float newMax = Math.max(ledger.maxHealth(), maxHealth);
        float accumulated = ledger.accumulated() + damage;
        LEDGERS.put(id, new Ledger(newMax, accumulated, now, level.dimension().location(), target.getType()));
        if (accumulated >= newMax) {
            KillOrder existing = KILLS.get(id);
            long due = now + KILL_DELAY;
            if (existing == null || due < existing.tick()) {
                KILLS.put(id, new KillOrder(level, player, due));
            }
        }
    }

    private static LivingEntity resolve(ServerLevel level, UUID id) {
        Entity entity = level.getEntity(id);
        return entity instanceof LivingEntity living ? living : null;
    }

    private static int pursuitTag(LivingEntity target) {
        CompoundTag data = target.getPersistentData();
        return data.getInt(ModEffects.TAG_PURSUIT_ACTIVATIONS);
    }

    private static boolean isEligibleWeapon(ItemStack stack) {
        return stack.is(ModItems.STANDARD_ISSUE_SWORD.get())
                || stack.getItem() instanceof AdvancedDaggerItem;
    }

    private static float calculateDamage(Player player, LivingEntity target, ItemStack stack) {
        float charge = player.getAttackStrengthScale(0.5F);
        if (charge < 0.25F) {
            return 0.0F;
        }
        float base = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float enchant = EnchantmentHelper.getDamageBonus(stack, target.getMobType());
        float damage = base * (0.2F + charge * charge * 0.8F) + enchant * charge;
        if (charge > 0.9F && player.fallDistance > 0.0F && !player.onGround()
                && !player.onClimbable() && !player.isInWater() && !player.isPassenger()
                && !player.isSprinting()) {
            damage *= 1.5F;
        }
        return Math.max(0.0F, damage);
    }

    /** Kills through hurt so proxies that forward damage to their own health storage also see the death. */
    private static void forceDeath(LivingEntity target, Player attacker) {
        DamageSource source = target.damageSources().playerAttack(attacker);
        int attempts = Math.min(256, Math.max(4, (int) Math.ceil(target.getMaxHealth() / 50.0F) + 4));
        for (int i = 0; i < attempts && target.isAlive() && !target.isRemoved(); i++) {
            target.invulnerableTime = 0;
            float before = target.getHealth();
            target.hurt(source, 50.0F);
            if (target.isDeadOrDying() || target.isRemoved()) {
                return;
            }
            if (target.getHealth() >= before && i > 2) {
                break;
            }
        }
        if (target.isAlive() && !target.isRemoved()) {
            target.setHealth(0.0F);
            target.die(source);
        }
    }

    private IndependentDamageLedger() {
    }
}
