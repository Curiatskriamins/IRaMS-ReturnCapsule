package com.curiats.iramskr.event;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.compat.BossBars;
import com.curiats.iramskr.entity.humanoid.NeutralHumanoid;
import com.curiats.iramskr.guard.damage.PlayerEquipmentDamage;
import com.curiats.iramskr.registry.ModEffects;
import com.curiats.iramskr.registry.ModItems;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class InhibitorRemains {
    private static final double TRIGGER_CHANCE = 0.10D;

    private static final double PROJECTILE_SCAN_RADIUS = 32.0D;

    private static final int OVERFLOW_WINDOW = 100;

    private static final int OVERFLOW_TIMEOUT = 200;

    private static final int FREEZE_CAP_TICKS = 1200;

    private static final int REGEN_DURATION = 200;

    private static final int SUPPRESS_DURATION = 200;

    private static final int SLOWNESS_FALLBACK_AMPLIFIER = 2;

    private static final Map<UUID, Long> CURIO_TICK = new ConcurrentHashMap<>();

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

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamageTaken(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || (event.isCancelable() && event.isCanceled())) {
            return;
        }
        if (!isActive(player) || event.getAmount() <= 0.0F) {
            return;
        }
        Entity source = event.getSource().getEntity();
        if (!(source instanceof LivingEntity attacker) || attacker instanceof Player || attacker == player) {
            return;
        }
        if (player.getRandom().nextDouble() >= TRIGGER_CHANCE) {
            return;
        }
        suppress(player, attacker, event.getAmount());
    }

    private static void suppress(ServerPlayer player, LivingEntity attacker, float damage) {
        float maxHealth = Math.max(1.0F, player.getMaxHealth());
        int weaknessLevel = (int) Math.ceil(damage * 5.0F / maxHealth);
        attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, SUPPRESS_DURATION,
                Math.max(0, weaknessLevel - 1), false, false, false));

        double playerSpeed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        if (playerSpeed <= 1.0E-4D) {
            playerSpeed = 0.1D;
        }
        double attackerSpeed = attacker.getAttributeValue(Attributes.MOVEMENT_SPEED);
        int slowLevel = Math.max(1, (int) Math.floor((attackerSpeed / playerSpeed) / 2.0D));
        attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SUPPRESS_DURATION,
                Math.max(0, slowLevel - 1), false, false, false));

        applyFreeze(attacker, Math.min(100, 20 + (int) (damage * 2.0F)));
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
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        CURIO_TICK.remove(id);
        OVERFLOW.remove(id);
        APPLIED_REGEN.remove(id);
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
