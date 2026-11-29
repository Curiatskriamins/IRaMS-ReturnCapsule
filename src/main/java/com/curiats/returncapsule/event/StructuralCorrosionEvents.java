package com.curiats.returncapsule.event;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.registry.ModEffects;
import com.curiats.returncapsule.util.TrueDamage;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Structural corrosion: armour and damage reduction stop working (all incoming damage is replayed as true damage),
 * healing is refused, and a failed true damage hit falls back to eating max health.
 */
@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class StructuralCorrosionEvents {

    public static final int DURATION_TICKS = 200;

    private static final String TAG_DRAINED = "returncapsule_corrosion_drained";

    private static final java.util.UUID DRAIN_ID = java.util.UUID.fromString("c1a2e3f4-5b67-489a-9bcd-ef0123456789");

    private static final Map<UUID, Float> DRAINED = new ConcurrentHashMap<>();

    /** Corroded mobs are pinned to the position they were marked at. */
    private static final Map<UUID, double[]> PINNED = new ConcurrentHashMap<>();

    private static final ThreadLocal<Boolean> REPLAYING = ThreadLocal.withInitial(() -> false);

    /** Set while the dagger's own 1 point strike runs, so that one hit stays ordinary damage. */
    private static final ThreadLocal<Boolean> DIRECT_STRIKE = ThreadLocal.withInitial(() -> false);

    public static boolean corroded(LivingEntity entity) {
        return entity.hasEffect(ModEffects.STRUCTURAL_CORROSION.get());
    }

    /** Dagger hit in corrosion mode: one point of max health and the corrosion mark, no ordinary damage. */
    public static void applyCorrosionHit(ServerPlayer player, LivingEntity target) {
        if (com.curiats.returncapsule.util.Pets.isPet(target)) {
            return;
        }
        target.addEffect(new MobEffectInstance(ModEffects.STRUCTURAL_CORROSION.get(), DURATION_TICKS, 0, false, true, true));
        // One real point of ordinary damage first (aggro, hurt animation, hurt sound), then one point of max health.
        target.invulnerableTime = 0;
        DIRECT_STRIKE.set(true);
        try {
            target.hurt(player.damageSources().playerAttack(player), 1.0F);
        } finally {
            DIRECT_STRIKE.set(false);
        }
        if (!target.isDeadOrDying()) {
            drainMaxHealth(target, 1.0F);
        }
    }

    public static boolean pinned(LivingEntity entity) {
        return canPin(entity);
    }

    /** Players never get pinned; bosses keep their movement so their fights cannot soft-lock. */
    public static boolean canPin(LivingEntity entity) {
        if (entity instanceof net.minecraft.world.entity.player.Player
                || com.curiats.returncapsule.util.Pets.isPet(entity) || !corroded(entity)) {
            return false;
        }
        var id = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        return !com.curiats.returncapsule.compat.BossBars.hasBar(entity)
                && (id == null || !com.curiats.returncapsule.Config.anchorGuardBoss(id.toString()));
    }

    /** Non-player targets with the mark cannot move; their position is written back every tick. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingTick(net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent event) {
        LivingEntity living = event.getEntity();
        if (living.level().isClientSide) {
            return;
        }
        UUID id = living.getUUID();
        if (!corroded(living)) {
            PINNED.remove(id);
            DRAINED.remove(id);
            return;
        }
        if (!canPin(living) || living.isPassenger()) {
            PINNED.remove(id);
            return;
        }
        double[] anchor = PINNED.computeIfAbsent(id, key -> new double[]{living.getX(), living.getY(), living.getZ()});
        double dx = living.getX() - anchor[0];
        double dy = living.getY() - anchor[1];
        double dz = living.getZ() - anchor[2];
        if (dx * dx + dy * dy + dz * dz > 0.0025D) {
            living.setPos(anchor[0], anchor[1], anchor[2]);
        }
        if (living.getDeltaMovement().lengthSqr() > 1.0E-6D) {
            living.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        }
        if (living instanceof net.minecraft.world.entity.Mob mob) {
            mob.getNavigation().stop();
        }
    }

    public static void drainMaxHealth(LivingEntity target, float amount) {
        var attribute = target.getAttribute(Attributes.MAX_HEALTH);
        if (attribute == null || amount <= 0.0F) {
            return;
        }
        float allowed = Math.min(amount, target.getMaxHealth() - 1.0F);
        if (allowed <= 0.0F) {
            return;
        }
        CompoundTag data = target.getPersistentData();
        float total = DRAINED.getOrDefault(target.getUUID(), data.getFloat(TAG_DRAINED)) + allowed;
        DRAINED.put(target.getUUID(), total);
        data.putFloat(TAG_DRAINED, total);
        attribute.removeModifier(DRAIN_ID);
        attribute.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                DRAIN_ID, "returncapsule:corrosion_drain", -total,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION));
        if (target.getHealth() > target.getMaxHealth()) {
            target.setHealth(target.getMaxHealth());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || REPLAYING.get() || DIRECT_STRIKE.get()
                || !(target instanceof Enemy) || com.curiats.returncapsule.util.Pets.isPet(target)
                || !corroded(target)) {
            return;
        }
        if (event.getSource().is(TrueDamage.STRUCTURAL_CORROSION)) {
            return;
        }
        if (com.curiats.returncapsule.util.Pets.isPet(target)) {
            return;
        }
        float amount = event.getAmount();
        if (amount <= 0.0F) {
            return;
        }
        event.setCanceled(true);
        REPLAYING.set(true);
        try {
            target.invulnerableTime = 0;
            float before = target.getHealth();
            target.hurt(TrueDamage.corrosion((ServerLevel) target.level(), event.getSource().getDirectEntity(),
                    event.getSource().getEntity()), amount);
            // True damage that failed to take health (immunity, caps, invulnerability) eats max health instead.
            if (target.isAlive() && target.getHealth() > before - 1.0E-4F) {
                drainMaxHealth(target, amount);
            }
        } finally {
            REPLAYING.set(false);
        }
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof Enemy && !(entity instanceof net.minecraft.world.entity.player.Player)
                && !com.curiats.returncapsule.util.Pets.isPet(entity) && corroded(entity)) {
            event.setAmount(0.0F);
        }
    }

    public static void forget(UUID id) {
        DRAINED.remove(id);
        PINNED.remove(id);
    }

    @SubscribeEvent
    public static void onDeath(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
        LivingEntity living = event.getEntity();
        forget(living.getUUID());
        living.getPersistentData().remove(TAG_DRAINED);
    }

    @SubscribeEvent
    public static void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        forget(event.getEntity().getUUID());
    }

    private StructuralCorrosionEvents() {
    }
}
