package com.curiats.returncapsule.event;

import com.curiats.returncapsule.Config;
import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.compat.PlayerEquipment;
import com.curiats.returncapsule.event.DownedState;
import com.curiats.returncapsule.registry.ModEffects;
import com.curiats.returncapsule.util.TrueDamage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class StandardLock {
    private static final float LOCK_DAMAGE_MULTIPLIER = 3.2F;

    private static final int LOCK_TICKS = 200;

    private static final double LOCK_RADIUS = 16.0D;

    private record Account(float health, float credited) {
    }

    private record Recent(int entityId, long tick) {
    }

    private record Lock(Map<UUID, Long> owners) {
    }

    private static final Map<UUID, Account> ACCOUNTS = new ConcurrentHashMap<>();

    private static final Map<UUID, List<Recent>> ATTACKERS = new ConcurrentHashMap<>();

    private static final Map<UUID, Lock> LOCKED = new ConcurrentHashMap<>();

    private static final Map<UUID, Long> LOCKDOWN_UNTIL = new ConcurrentHashMap<>();

    public static boolean isLockdownActive(ServerPlayer player) {
        Long until = LOCKDOWN_UNTIL.get(player.getUUID());
        return until != null && player.level().getGameTime() <= until;
    }

    public static boolean isLocked(LivingEntity entity) {
        Lock lock = LOCKED.get(entity.getUUID());
        if (lock == null) {
            return false;
        }
        long now = entity.level().getGameTime();
        lock.owners().entrySet().removeIf(entry -> now > entry.getValue());
        if (lock.owners().isEmpty()) {
            LOCKED.remove(entity.getUUID());
            return false;
        }
        return true;
    }

    public static void credit(ServerPlayer player, float amount) {
        UUID id = player.getUUID();
        Account account = ACCOUNTS.get(id);
        if (account == null) {
            ACCOUNTS.put(id, new Account(player.getHealth(), Math.max(0.0F, amount)));
        } else {
            ACCOUNTS.put(id, new Account(account.health(), account.credited() + Math.max(0.0F, amount)));
        }
    }

    public static void noteAttack(ServerPlayer player, LivingEntity attacker) {
        long now = player.level().getGameTime();
        if (attacker == null || attacker == player) {
            return;
        }
        List<Recent> list = ATTACKERS.computeIfAbsent(player.getUUID(), key -> new ArrayList<>());
        list.removeIf(entry -> now - entry.tick() > LOCK_TICKS);
        list.add(new Recent(attacker.getId(), now));
        while (list.size() > 64) {
            list.remove(0);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            noteAttack(player, event.getSource().getEntity() instanceof LivingEntity living ? living : null);

            if (LOCKDOWN_UNTIL.containsKey(player.getUUID())) {
                LOCKDOWN_UNTIL.put(player.getUUID(), player.level().getGameTime() + LOCK_TICKS);
            }
            return;
        }
        if (event.getSource().is(TrueDamage.STRUCTURAL_CORROSION)) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (event.getEntity() instanceof net.minecraft.world.entity.player.Player) {
            LOCKED.remove(event.getEntity().getUUID());
            return;
        }
        Lock lock = LOCKED.get(event.getEntity().getUUID());
        if (lock == null || !lock.owners().containsKey(player.getUUID())
                || event.getSource().is(TrueDamage.STANDARD_LOCK)) {
            return;
        }

        event.setCanceled(true);
        applyLockHit(player, event.getEntity());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        long now = event.getServer().overworld().getGameTime();
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            if (!Config.EQUIPMENT_SET_ENABLED.get() || !PlayerEquipment.wearingFullSet(player)) {
                ACCOUNTS.remove(player.getUUID());
                continue;
            }
            if (now % 10L == 0L) {
                reconcile(player, now);
            }
            Long lockdown = LOCKDOWN_UNTIL.get(player.getUUID());
            if (lockdown != null && now > lockdown) {
                LOCKDOWN_UNTIL.remove(player.getUUID());
            }
        }
        tickLocks(event, now);
    }

    private static void reconcile(ServerPlayer player, long now) {
        UUID id = player.getUUID();
        Account account = ACCOUNTS.get(id);
        float health = player.getHealth();
        if (DownedState.isDowned(player)) {
            ACCOUNTS.put(id, new Account(health, 0.0F));
            return;
        }
        if (account == null) {
            ACCOUNTS.put(id, new Account(health, 0.0F));
            return;
        }
        float actualDrop = account.health() - health;
        if (actualDrop > account.credited() + 0.5F) {
            ReturnCapsuleMod.LOGGER.info("[lock] accounting gap drop={} credited={} player={}",
                    actualDrop, account.credited(), player.getName().getString());
            LOCKDOWN_UNTIL.put(id, now + LOCK_TICKS);
            lockNearbyAttackers(player, now);
        }
        ACCOUNTS.put(id, new Account(health, 0.0F));
    }

    private static void lockNearbyAttackers(ServerPlayer player, long now) {
        List<Recent> recent = ATTACKERS.getOrDefault(player.getUUID(), List.of());
        recent.removeIf(entry -> now - entry.tick() > LOCK_TICKS);
        for (Recent entry : recent) {
            var entity = player.level().getEntity(entry.entityId());
            if (!(entity instanceof LivingEntity living) || !living.isAlive()
                    || living instanceof net.minecraft.world.entity.player.Player
                    || living.distanceToSqr(player) > LOCK_RADIUS * LOCK_RADIUS) {
                continue;
            }
            LOCKED.computeIfAbsent(living.getUUID(), key -> new Lock(new ConcurrentHashMap<>()))
                    .owners().put(player.getUUID(), now + LOCK_TICKS);
            living.addEffect(new MobEffectInstance(ModEffects.STANDARD_LOCK.get(), LOCK_TICKS, 0, false, false));
        }
    }

    private static void tickLocks(TickEvent.ServerTickEvent event, long now) {
        boolean enabled = Config.EQUIPMENT_SET_ENABLED.get();
        Iterator<Map.Entry<UUID, Lock>> iterator = LOCKED.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Lock> entry = iterator.next();
            var firstOwner = entry.getValue().owners().keySet().stream().findFirst().orElse(null);
            if (firstOwner != null) {
                ServerPlayer firstPlayer = event.getServer().getPlayerList().getPlayer(firstOwner);
                if (firstPlayer != null) {
                    var targetEntity = ((ServerLevel) firstPlayer.level()).getEntity(entry.getKey());
                    if (targetEntity instanceof net.minecraft.world.entity.player.Player) {
                        iterator.remove();
                        continue;
                    }
                }
            }
            Map<UUID, Long> owners = entry.getValue().owners();
            owners.entrySet().removeIf(owner -> now > owner.getValue());
            if (owners.isEmpty()) {
                iterator.remove();
                continue;
            }
            Entity target = null;
            for (Map.Entry<UUID, Long> ownerEntry : owners.entrySet()) {
                ServerPlayer owner = event.getServer().getPlayerList().getPlayer(ownerEntry.getKey());
                if (owner == null || owner.level().isClientSide
                        || !enabled || !PlayerEquipment.wearingFullSet(owner)) {
                    continue;
                }
                if (target == null) {
                    target = ((ServerLevel) owner.level()).getEntity(entry.getKey());
                }
                if (!(target instanceof LivingEntity living) || !living.isAlive()) {
                    break;
                }

                for (int i = 0; i < 5 && living.isAlive(); i++) {
                    applyLockHit(owner, living);
                }
            }
            if (target != null && (!(target instanceof LivingEntity living) || !living.isAlive())) {
                iterator.remove();
            }
        }
    }

    private static final String TAG_DRAINED = "returncapsule_lock_drained";

    private static final java.util.UUID DRAIN_ID = java.util.UUID.fromString("a7c2e5f1-3b4d-4e6f-8a9b-1c2d3e4f5a6b");

    private static final String TAG_LOCK_CAP = "returncapsule_lock_cap";

    @SubscribeEvent
    public static void onDrainedTick(net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || entity.isRemoved() || entity.isDeadOrDying()
                || entity instanceof net.minecraft.world.entity.player.Player) {
            return;
        }
        if (entity.getPersistentData().getFloat(TAG_LOCK_CAP) <= 0.0F
                && entity.getPersistentData().getDouble(TAG_DRAINED) <= 0.0D) {
            return;
        }
        reapplyDrain(entity);
    }

    private static void reapplyDrain(LivingEntity entity) {
        var attribute = entity.getAttribute(Attributes.MAX_HEALTH);
        if (attribute == null) {
            return;
        }
        float cap = entity.getPersistentData().getFloat(TAG_LOCK_CAP);
        if (cap <= 0.0F) {
            cap = entity.getMaxHealth();
            entity.getPersistentData().putFloat(TAG_LOCK_CAP, cap);
        }
        attribute.removeModifier(DRAIN_ID);
        float current = (float) attribute.getValue();
        if (current > cap) {
            attribute.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                    DRAIN_ID, "returncapsule:standard_lock_drain", (double) cap - current,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION));
        }
        if (entity.getHealth() > entity.getMaxHealth()) {
            entity.setHealth(entity.getMaxHealth());
        }
    }

    private static void applyLockHit(ServerPlayer owner, LivingEntity target) {
        if (target instanceof net.minecraft.world.entity.player.Player) {
            return;
        }
        if (!(owner.level() instanceof ServerLevel level)) {
            return;
        }
        var attribute = target.getAttribute(Attributes.MAX_HEALTH);
        if (attribute == null) {
            return;
        }
        float attack = (float) owner.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float amount = Math.max(1.0F, attack * LOCK_DAMAGE_MULTIPLIER);
        float currentMax = target.getMaxHealth();
        if (currentMax - amount <= 0.0F) {
            target.die(TrueDamage.lock(level, owner, owner));
            return;
        }
        var data = target.getPersistentData();
        data.putDouble(TAG_DRAINED, data.getDouble(TAG_DRAINED) + amount);
        data.putFloat(TAG_LOCK_CAP, Math.max(1.0F, currentMax - amount));
        reapplyDrain(target);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !Config.EQUIPMENT_SET_ENABLED.get()
                || !PlayerEquipment.wearingFullSet(player)) {
            return;
        }
        if (DownedState.isDowned(player)) {
            return;
        }
        Long until = LOCKDOWN_UNTIL.get(player.getUUID());
        if (until == null || player.level().getGameTime() > until) {
            LOCKDOWN_UNTIL.remove(player.getUUID());
            return;
        }
        if (event.getSource().is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)
                || event.getSource().is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD)) {
            return;
        }
        event.setCanceled(true);
        player.setHealth(1.0F);
        player.invulnerableTime = 20;
        ReturnCapsuleMod.LOGGER.info("[lock] death rejected source={} player={}",
                event.getSource().getMsgId(), player.getName().getString());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        ACCOUNTS.remove(id);
        ATTACKERS.remove(id);
        LOCKDOWN_UNTIL.remove(id);
        LOCKED.entrySet().removeIf(entry -> {
            entry.getValue().owners().remove(id);
            return entry.getValue().owners().isEmpty();
        });
    }

    private StandardLock() {
    }
}
