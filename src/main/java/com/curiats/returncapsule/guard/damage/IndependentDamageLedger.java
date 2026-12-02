package com.curiats.returncapsule.guard.damage;
import com.curiats.returncapsule.guard.damage.HealthAccess;
import com.curiats.returncapsule.guard.damage.IndependentDamageLedger;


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
                || target instanceof Player || target instanceof com.curiats.returncapsule.entity.humanoid.NeutralHumanoid
                || com.curiats.returncapsule.util.Pets.isPet(target)
                || target.isDeadOrDying()
                || !isEligibleWeapon(player.getMainHandItem())
                || !(player.level() instanceof ServerLevel level)
                || player.distanceToSqr(target) > 64.0D) {
            return;
        }
        ResourceLocation typeId = EntityType.getKey(target.getType());
        if (typeId != null && EXEMPT_TYPES.contains(typeId)) {
            return;
        }
        float maxHealth = com.curiats.returncapsule.guard.damage.HealthAccess.getMax(target);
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
            OBSERVATIONS.put(id, new Observation(id, level, player, com.curiats.returncapsule.guard.damage.HealthAccess.getCurrent(target), damage,
                    level.getGameTime() + OBSERVE_TICKS, pursuitTag(target)));
        } else {
            OBSERVATIONS.put(id, new Observation(id, previous.level(), previous.attacker(), previous.preHealth(),
                    previous.damage() + damage, previous.tick(), previous.pursuitBefore()));
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() == null) {
            return;
        }
        UUID id = event.getEntity().getUUID();
        if (id == null) {
            return;
        }
        OBSERVATIONS.remove(id);
        LEDGERS.remove(id);
        KILLS.remove(id);
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        Entity entity = event.getEntity();
        if (entity == null) {
            return;
        }
        UUID id = entity.getUUID();
        if (id == null) {
            return;
        }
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
                continue;
            }
            float delta = observation.preHealth() - com.curiats.returncapsule.guard.damage.HealthAccess.getCurrent(target);
            if (delta > NO_REACTION) {
                continue;
            }
            float maxHealth = com.curiats.returncapsule.guard.damage.HealthAccess.getMax(target);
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
        float newMax = maxHealth;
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

    private static void forceDeath(LivingEntity target, Player attacker) {
        DamageSource source = target.damageSources().playerAttack(attacker);
        int attempts = Math.min(256, Math.max(4, (int) Math.ceil(com.curiats.returncapsule.guard.damage.HealthAccess.getMax(target) / 50.0F) + 4));
        for (int i = 0; i < attempts && target.isAlive() && !target.isRemoved(); i++) {
            target.invulnerableTime = 0;
            float before = com.curiats.returncapsule.guard.damage.HealthAccess.getCurrent(target);
            target.hurt(source, 50.0F);
            if (target.isDeadOrDying() || target.isRemoved()) {
                return;
            }
            if (com.curiats.returncapsule.guard.damage.HealthAccess.getCurrent(target) >= before && i > 2) {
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
