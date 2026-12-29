package com.curiats.iramskr.event;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.curiats.iramskr.Config;
import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.compat.BossBars;
import com.curiats.iramskr.compat.CuriosBridge;
import com.curiats.iramskr.compat.PlayerEquipment;
import com.curiats.iramskr.entity.humanoid.NeutralHumanoid;
import com.curiats.iramskr.guard.damage.PlayerEquipmentDamage;
import com.curiats.iramskr.guard.health.DirectHealthWriteGuard;
import com.curiats.iramskr.mixin.LivingEntityHealthAccessor;
import com.curiats.iramskr.registry.ModEffects;
import com.curiats.iramskr.registry.ModItems;
import com.curiats.iramskr.util.NewOrderStorage;
import com.curiats.iramskr.util.Pets;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class InhibitorRemains {
    private static final double PROJECTILE_SCAN_RADIUS = 32.0D;

    private static final int OVERFLOW_WINDOW = 100;

    private static final int OVERFLOW_TIMEOUT = 200;

    private static final int FREEZE_CAP_TICKS = 1200;

    private static final int REGEN_DURATION = 200;

    private static final int SLOWNESS_FALLBACK_AMPLIFIER = 2;

    private static final Map<UUID, Long> CURIO_TICK = new ConcurrentHashMap<>();

    private static final Map<UUID, Long> DEATH_GUARD_UNTIL = new ConcurrentHashMap<>();

    private static final Map<UUID, Long> DAMAGE_SECOND = new ConcurrentHashMap<>();

    private static final Map<UUID, Float> DAMAGE_TAKEN = new ConcurrentHashMap<>();

    private static final float SINGLE_HIT_CAP_FRACTION = 0.35F;

    private static final float STIGMATA_HIT_CAP_FRACTION = 0.25F;

    private static final long DEATH_GUARD_TICKS = 60L;

    private static final float DAMAGE_PER_SECOND_FRACTION = 0.50F;

    private static final Map<UUID, Map<UUID, Overflow>> OVERFLOW = new HashMap<>();

    private static final Map<UUID, Integer> APPLIED_REGEN = new HashMap<>();

    private static final Map<UUID, Mob> FROZEN = new HashMap<>();

    private static final UUID FREEZE_SPEED_ID = UUID.fromString("8f2e3a1c-4b5d-4e6f-9a7b-1c2d3e4f5a6b");

    private static final class Overflow {
        private float points;
        private long windowStart;
        private long lastActivity;
        private int regenLevel;
    }

    public static void noteCurio(Player player) {
        CURIO_TICK.put(player.getUUID(), player.level().getGameTime());
    }

    public static boolean isEquippedInCurio(Player player) {
        return player != null
                && !CuriosBridge.findEquipped(player, ModItems.INHIBITOR_REMAINS.get()).isEmpty();
    }

    public static float capSingleHit(ServerPlayer player, float amount) {
        if (amount <= 0.0F || !Float.isFinite(amount) || !isEquippedInCurio(player)) {
            return amount;
        }
        float maxHealth = player.getMaxHealth();
        if (!Float.isFinite(maxHealth) || maxHealth <= 0.0F) {
            return amount;
        }
        return Math.min(amount, maxHealth * SINGLE_HIT_CAP_FRACTION);
    }

    public static float capStigmataHit(ServerPlayer player, float amount) {
        if (amount <= 0.0F || !Float.isFinite(amount) || !isEquippedInCurio(player)) {
            return amount;
        }
        float maxHealth = player.getMaxHealth();
        if (!Float.isFinite(maxHealth) || maxHealth <= 0.0F) {
            return amount;
        }
        return Math.min(amount, maxHealth * STIGMATA_HIT_CAP_FRACTION);
    }

    public static float applyPerSecondCap(ServerPlayer player, float amount) {
        if (amount <= 0.0F || !Float.isFinite(amount) || !isEquippedInCurio(player)) {
            return amount;
        }
        float maxHealth = player.getMaxHealth();
        if (!Float.isFinite(maxHealth) || maxHealth <= 0.0F) {
            return amount;
        }
        UUID id = player.getUUID();
        long second = player.level().getGameTime() / 20L;
        Long known = DAMAGE_SECOND.get(id);
        float spent = known != null && known == second
                ? DAMAGE_TAKEN.getOrDefault(id, 0.0F) : 0.0F;
        float allowed = Math.max(0.0F, maxHealth * DAMAGE_PER_SECOND_FRACTION - spent);
        float result = Math.min(amount, allowed);
        DAMAGE_SECOND.put(id, second);
        DAMAGE_TAKEN.put(id, spent + result);
        return result;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFinalDamage(LivingDamageEvent event) {
        if (event.isCanceled() || event.getEntity().level().isClientSide
                || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        boolean handledBySet = Config.EQUIPMENT_SET_ENABLED.get()
                && PlayerEquipment.wearingFullSet(player);
        if (handledBySet || StigmataEvents.wearing(player)) {
            return;
        }
        float amount = capSingleHit(player, event.getAmount());
        event.setAmount(applyPerSecondCap(player, amount));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLethal(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!isEquippedInCurio(player)) {
            return;
        }
        long now = player.level().getGameTime();
        Long until = DEATH_GUARD_UNTIL.get(player.getUUID());
        if (until == null || now >= until) {
            DEATH_GUARD_UNTIL.put(player.getUUID(), now + DEATH_GUARD_TICKS);
        }
        event.setCanceled(true);
        restoreFullHealth(player);
    }

    private static void restoreFullHealth(ServerPlayer player) {
        DirectHealthWriteGuard.enter();
        try {
            player.getEntityData().set(LivingEntityHealthAccessor.iramskr$healthData(),
                    player.getMaxHealth());
        } finally {
            DirectHealthWriteGuard.exit();
        }
    }

    public static boolean isActive(Player player) {
        Long curio = CURIO_TICK.get(player.getUUID());
        long now = player.level().getGameTime();
        if (curio != null && now >= curio && now - curio <= 2L) {
            return true;
        }
        if (player.getInventory() == null) {
            return false;
        }
        int size = player.getInventory().getContainerSize();
        for (int i = 0; i < size; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(ModItems.INHIBITOR_REMAINS.get())) {
                return true;
            }
        }
        return false;
    }

    public static boolean isFrozen(Mob mob) {
        return mob != null && FROZEN.containsKey(mob.getUUID());
    }

    public static void applyFreeze(LivingEntity attacker, int ticks) {
        freeze(attacker, ticks);
    }

    public static boolean isUnprotectedDamage(DamageSource source) {
        return source.is(DamageTypeTags.BYPASSES_ARMOR)
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || PlayerEquipmentDamage.isProtectionExcluded(source);
    }

    public static void onProtectionFailure(ServerPlayer player, LivingEntity attacker, float lost) {
        if (lost <= 0.0F || attacker == null || attacker instanceof Player || !isActive(player)) {
            return;
        }
        if (!ProtectionSets.isProtected(player)) {
            return;
        }
        Map<UUID, Overflow> map = OVERFLOW.computeIfAbsent(player.getUUID(), key -> new HashMap<>());
        Overflow overflow = map.computeIfAbsent(attacker.getUUID(), key -> new Overflow());
        long now = player.level().getGameTime();
        overflow.points += lost;
        if (overflow.windowStart == 0L) {
            overflow.windowStart = now;
        }
        overflow.lastActivity = now;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        if (!isActive(player)) {
            clearPlayer(player);
            return;
        }
        if (player.tickCount % 20 == 0) {
            applySuppressionAura(player);
        }
        Map<UUID, Overflow> map = OVERFLOW.get(player.getUUID());
        if (map == null || map.isEmpty()) {
            releaseRegeneration(player);
            return;
        }
        long now = player.level().getGameTime();
        int bestLevel = 0;
        Iterator<Map.Entry<UUID, Overflow>> iterator = map.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Overflow> entry = iterator.next();
            Overflow overflow = entry.getValue();
            LivingEntity attacker = resolveAttacker(player, entry.getKey());
            if (attacker == null || attacker.isRemoved() || attacker.isDeadOrDying()
                    || now - overflow.lastActivity > OVERFLOW_TIMEOUT) {
                iterator.remove();
                continue;
            }
            if (overflow.points > 0.0F && now - overflow.windowStart >= OVERFLOW_WINDOW) {
                settle(player, attacker, overflow, now);
            }
            if (overflow.regenLevel > bestLevel) {
                bestLevel = overflow.regenLevel;
            }
        }
        if (map.isEmpty()) {
            OVERFLOW.remove(player.getUUID());
            releaseRegeneration(player);
            return;
        }

        if (bestLevel > 0 && player.tickCount % 20 == 0) {
            int amplifier = Math.min(20, bestLevel - 1);
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, REGEN_DURATION,
                    amplifier, false, false, false));
            APPLIED_REGEN.put(player.getUUID(), amplifier);
        }
    }

    private static void settle(ServerPlayer player, LivingEntity attacker, Overflow overflow, long now) {
        float points = overflow.points;
        int level = regenerationLevel(points);
        overflow.points = 0.0F;
        overflow.windowStart = 0L;
        overflow.lastActivity = now;

        overflow.regenLevel = Math.max(overflow.regenLevel, level);
        if (overflow.regenLevel > 0 && level > 0) {
            int amplifier = Math.min(20, overflow.regenLevel - 1);
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, REGEN_DURATION,
                    amplifier, false, false, false));
            APPLIED_REGEN.put(player.getUUID(), amplifier);
        }
        int freezeTicks = Math.min(FREEZE_CAP_TICKS, (int) Math.floor(points * 3.0F * 20.0F));
        if (freezeTicks > 0) {
            freeze(attacker, freezeTicks);
        }
    }

    private static void applySuppressionAura(ServerPlayer player) {
        double centerY = player.getY() + player.getBbHeight() * 0.5D;
        AABB area = new AABB(player.getX() - 4.0D, centerY - 2.0D, player.getZ() - 4.0D,
                player.getX() + 4.0D, centerY + 2.0D, player.getZ() + 4.0D);
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class, area)) {
            if (target == player || target.isDeadOrDying() || target instanceof Player
                    || Pets.isPet(target) || NewOrderStorage.isSummon(target)
                    || !(target instanceof Enemy
                    || target.getType().getCategory() == MobCategory.MONSTER)) {
                continue;
            }
            AttributeInstance attackAttribute = target.getAttribute(Attributes.ATTACK_DAMAGE);
            AttributeInstance speedAttribute = target.getAttribute(Attributes.ATTACK_SPEED);
            double attack = attackAttribute == null ? 0.0D : attackAttribute.getValue();
            double speed = speedAttribute == null ? 0.0D : speedAttribute.getValue();
            double score = (attack + target.getMaxHealth()) * 0.04D * speed;
            if (!Double.isFinite(score) || score <= 0.0D) {
                continue;
            }
            int amplifier = Math.min(19, Math.max(0, (int) Math.ceil(score / 10.0D) - 1));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, amplifier,
                    false, true, true));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, amplifier,
                    false, true, true));
        }
    }

    public static int regenerationLevel(float points) {
        int level = 0;
        while (5.0D * (level + 1) * (level + 4) <= points) {
            level++;
        }
        return level;
    }

    private static LivingEntity resolveAttacker(ServerPlayer player, UUID id) {
        if (!(player.level() instanceof ServerLevel level)) {
            return null;
        }
        Entity entity = level.getEntity(id);
        return entity instanceof LivingEntity living ? living : null;
    }

    private static void releaseRegeneration(ServerPlayer player) {
        Integer amplifier = APPLIED_REGEN.remove(player.getUUID());
        if (amplifier == null) {
            return;
        }
        MobEffectInstance current = player.getEffect(MobEffects.REGENERATION);
        if (current != null && current.getAmplifier() == amplifier) {
            player.removeEffect(MobEffects.REGENERATION);
        }
    }

    private static void clearPlayer(ServerPlayer player) {
        OVERFLOW.remove(player.getUUID());
        releaseRegeneration(player);
        DAMAGE_SECOND.remove(player.getUUID());
        DAMAGE_TAKEN.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        CURIO_TICK.remove(id);
        OVERFLOW.remove(id);
        APPLIED_REGEN.remove(id);
        DEATH_GUARD_UNTIL.remove(id);
        DAMAGE_SECOND.remove(id);
        DAMAGE_TAKEN.remove(id);
    }

    private static void freeze(LivingEntity attacker, int ticks) {
        if (BossBars.hasBar(attacker)) {
            attacker.addEffect(new MobEffectInstance(ModEffects.INHIBITED.get(), ticks, 0, false, true, false));
            attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks,
                    SLOWNESS_FALLBACK_AMPLIFIER, false, false, false));
            return;
        }
        if (attacker instanceof Mob mob) {
            boolean alreadyInhibited = mob.hasEffect(ModEffects.INHIBITED.get());
            boolean applied = mob.addEffect(new MobEffectInstance(
                    ModEffects.INHIBITED.get(), ticks, 0, false, true, false));
            if (!applied && !alreadyInhibited) {
                return;
            }
            FROZEN.put(mob.getUUID(), mob);
            mob.setNoAi(true);
            AttributeInstance speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                speed.removeModifier(FREEZE_SPEED_ID);
                speed.addTransientModifier(new AttributeModifier(FREEZE_SPEED_ID,
                        "iramskr:inhibitor_freeze", -1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL));
            }
            return;
        }
        attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks,
                SLOWNESS_FALLBACK_AMPLIFIER, false, false, false));
    }

    private static void unfreeze(Mob mob) {
        mob.setNoAi(false);
        AttributeInstance speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(FREEZE_SPEED_ID);
        }
    }

    @SubscribeEvent
    public static void enforceFreeze(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide
                || !FROZEN.containsKey(mob.getUUID())) {
            return;
        }
        if (!mob.hasEffect(ModEffects.INHIBITED.get())) {
            FROZEN.remove(mob.getUUID());
            unfreeze(mob);
            return;
        }
        mob.setNoAi(true);
        mob.setTarget(null);
        mob.setLastHurtByMob(null);
        mob.setLastHurtByPlayer(null);
        mob.getNavigation().stop();
        mob.setDeltaMovement(0.0D, 0.0D, 0.0D);
        mob.hasImpulse = false;
        if (mob.tickCount % 5 == 0 && mob.level() instanceof ServerLevel level) {
            for (Projectile projectile : level.getEntitiesOfClass(Projectile.class, mob.getBoundingBox().inflate(PROJECTILE_SCAN_RADIUS))) {
                if (projectile.getOwner() == mob) {
                    projectile.setDeltaMovement(0.0D, 0.0D, 0.0D);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onFrozenHurt(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof Mob attacker
                && FROZEN.containsKey(attacker.getUUID())) {
            event.setCanceled(true);
            return;
        }
        if (event.getSource().getDirectEntity() instanceof Projectile projectile
                && projectile.getOwner() instanceof Mob owner && FROZEN.containsKey(owner.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        FROZEN.entrySet().removeIf(entry -> {
            Mob mob = entry.getValue();
            if (mob == null || mob.isRemoved() || mob.isDeadOrDying()
                    || !mob.hasEffect(ModEffects.INHIBITED.get())) {
                if (mob != null) {
                    if (!mob.isRemoved()) {
                        unfreeze(mob);
                    }
                }
                return true;
            }
            mob.setNoAi(true);
            mob.setTarget(null);
            mob.getNavigation().stop();
            mob.setDeltaMovement(0.0D, 0.0D, 0.0D);
            return false;
        });
    }

    @SubscribeEvent
    public static void onJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getEntity().getPersistentData().getBoolean("iramskr_frozen_display")) {
            event.setCanceled(true);
            return;
        }
        if (event.getEntity() instanceof Mob mob
                && mob.hasEffect(ModEffects.INHIBITED.get())) {
            FROZEN.put(mob.getUUID(), mob);
            mob.setInvisible(false);
            mob.setNoAi(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPetHurt(LivingDamageEvent event) {
        LivingEntity pet = event.getEntity();
        if (pet instanceof Player || pet.level().isClientSide) {
            return;
        }
        UUID owner = ownerOf(pet);
        if (owner == null || pet.level().getServer() == null) {
            return;
        }
        ServerPlayer player = pet.level().getServer().getPlayerList().getPlayer(owner);
        if (player == null || !isActive(player)) {
            return;
        }
        event.setAmount(event.getAmount() * 0.5F);
    }

    private static UUID ownerOf(LivingEntity pet) {
        if (pet instanceof TamableAnimal tame) {
            return tame.getOwnerUUID();
        }
        if (pet instanceof AbstractHorse horse) {
            return horse.isTamed() ? horse.getOwnerUUID() : null;
        }
        if (pet instanceof NeutralHumanoid humanoid) {
            return humanoid.getOwnerUUID();
        }
        return null;
    }

    private InhibitorRemains() {
    }
}
