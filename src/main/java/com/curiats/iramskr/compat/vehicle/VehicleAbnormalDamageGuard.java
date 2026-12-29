package com.curiats.iramskr.compat.vehicle;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.lang.reflect.Method;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.util.TrueDamage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class VehicleAbnormalDamageGuard {
    private static final float PUNISH_DAMAGE = 20000.0F;

    private static final Map<UUID, Target> TARGETS = new HashMap<>();

    private static final ThreadLocal<Boolean> APPLYING = ThreadLocal.withInitial(() -> false);

    private record Target(LivingEntity entity, long lastTick) {
    }

    public static boolean isYwzjVehicle(Entity entity) {
        if (entity == null) {
            return false;
        }
        for (Class<?> type = entity.getClass(); type != null; type = type.getSuperclass()) {
            if (type.getSimpleName().equals("AbstractVehicle")) {
                return true;
            }
        }
        return false;
    }

    public static boolean isVehicleLost(Entity vehicle) {
        if (vehicle == null || vehicle.isRemoved()) {
            return true;
        }
        try {
            Method destroyed = vehicle.getClass().getMethod("isDestroyed");
            if (Boolean.TRUE.equals(destroyed.invoke(vehicle))) {
                return true;
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
        try {
            Method health = vehicle.getClass().getMethod("getHealth");
            if (health.invoke(vehicle) instanceof Number number && number.floatValue() <= 0.0F) {
                return true;
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
        return false;
    }

    public static void onDirectHealthLoss(ServerPlayer player) {
        if (APPLYING.get() || !isYwzjVehicle(player.getVehicle())) {
            return;
        }
        LivingEntity attacker = attackerOf(player);
        if (attacker == null || attacker == player || attacker.isRemoved()) {
            return;
        }
        DamageSource source = player.getLastDamageSource();
        try {
            attacker.die(source == null ? attacker.damageSources().genericKill() : source);
        } catch (RuntimeException ignored) {
        }
        long now = attacker.level().getGameTime();
        Target current = TARGETS.get(attacker.getUUID());
        if (current == null || current.lastTick() != now) {
            punishTick(attacker);
            if (!attacker.isDeadOrDying() && !attacker.isRemoved()) {
                TARGETS.put(attacker.getUUID(), new Target(attacker, now));
            }
        }
    }

    private static LivingEntity attackerOf(ServerPlayer player) {
        DamageSource source = player.getLastDamageSource();
        if (source != null && source.getEntity() instanceof LivingEntity living && living != player) {
            return living;
        }
        Entity remembered = player.getLastHurtByMob();
        if (remembered instanceof LivingEntity living && living != player) {
            return living;
        }
        return null;
    }

    private static void punishTick(LivingEntity target) {
        if (target.isRemoved()) {
            return;
        }
        if (target instanceof Mob mob) {
            mob.setNoAi(true);
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        if (target.isDeadOrDying() || APPLYING.get()) {
            return;
        }
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }
        APPLYING.set(true);
        try {
            target.invulnerableTime = 0;
            target.hurt(target.damageSources().fellOutOfWorld(), PUNISH_DAMAGE);
            if (!target.isDeadOrDying()) {
                target.invulnerableTime = 0;
                target.hurt(TrueDamage.neutralIrms(level), PUNISH_DAMAGE);
            }
        } finally {
            APPLYING.set(false);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || TARGETS.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, Target>> iterator = TARGETS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Target> entry = iterator.next();
            LivingEntity target = entry.getValue().entity();
            if (target.isRemoved() || target.isDeadOrDying()) {
                iterator.remove();
                continue;
            }
            long now = target.level().getGameTime();
            if (entry.getValue().lastTick() == now) {
                continue;
            }
            punishTick(target);
            if (target.isRemoved() || target.isDeadOrDying()) {
                iterator.remove();
            } else {
                entry.setValue(new Target(target, now));
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        TARGETS.clear();
    }

    private VehicleAbnormalDamageGuard() {
    }
}
