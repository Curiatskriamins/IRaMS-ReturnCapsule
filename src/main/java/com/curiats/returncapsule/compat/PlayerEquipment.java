package com.curiats.returncapsule.compat;
import com.curiats.returncapsule.guard.damage.PlayerEquipmentDamage;


import com.curiats.returncapsule.Config;
import com.curiats.returncapsule.item.HumanoidArmorItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PlayerEquipment {
    private static final Map<UUID, Remembered> ATTACKERS = new ConcurrentHashMap<>();

    private static final int MEMORY_TICKS = 60;

    private static final int GATE_TICKS = 4;

    private record Remembered(LivingEntity attacker, long tick) {
    }

    private static final Map<UUID, Integer> HURT_TICK = new ConcurrentHashMap<>();

    private static final java.util.Set<UUID> PAYING = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static final ThreadLocal<Boolean> CONVERTING = ThreadLocal.withInitial(() -> false);

    public static void beginPayment(ServerPlayer player) {
        PAYING.add(player.getUUID());
    }

    public static void endPayment(ServerPlayer player) {
        PAYING.remove(player.getUUID());
    }

    public static boolean isPaying(ServerPlayer player) {
        return PAYING.contains(player.getUUID());
    }

    public static void markHurt(ServerPlayer player) {
        HURT_TICK.put(player.getUUID(), player.tickCount);
    }

    public static boolean insideHurt(ServerPlayer player) {
        Integer tick = HURT_TICK.get(player.getUUID());
        return tick != null && tick == player.tickCount;
    }

    public static boolean wearingFullSet(LivingEntity entity) {
        if (entity instanceof net.minecraft.world.entity.player.Player player && player.getInventory() == null) {
            return false;
        }
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (!(entity.getItemBySlot(slot).getItem() instanceof HumanoidArmorItem)) {
                return false;
            }
        }
        return true;
    }

    public static boolean holdingBlade(LivingEntity entity) {
        return entity.getMainHandItem().is(com.curiats.returncapsule.registry.ModItems.STANDARD_ISSUE_SWORD.get())
                || entity.getOffhandItem().is(com.curiats.returncapsule.registry.ModItems.STANDARD_ISSUE_SWORD.get());
    }

    public static void remember(ServerPlayer player, DamageSource source) {
        if (source.getEntity() instanceof LivingEntity attacker && attacker != player) {
            ATTACKERS.put(player.getUUID(), new Remembered(attacker, player.level().getGameTime()));
        }
    }

    public static void forget(ServerPlayer player) {
        UUID id = player.getUUID();
        ATTACKERS.remove(id);
        HURT_TICK.remove(id);
    }

    private static LivingEntity attackerOf(ServerPlayer player) {
        Remembered remembered = ATTACKERS.get(player.getUUID());
        if (remembered == null || remembered.attacker().isRemoved()
                || player.level().getGameTime() - remembered.tick() > MEMORY_TICKS) {
            return null;
        }
        return remembered.attacker();
    }

    public static void convert(ServerPlayer player, float loss) {
        if (loss <= 0.0F || CONVERTING.get()) {
            return;
        }

        net.minecraft.world.damagesource.DamageSource source =
                com.curiats.returncapsule.guard.damage.PlayerEquipmentDamage.lastSource(player);
        if (source == null || source.getEntity() instanceof ServerPlayer) {
            source = player.damageSources().generic();
        }
        CONVERTING.set(true);
        try {
            player.hurt(source, loss);
        } finally {
            CONVERTING.set(false);
        }
    }
    private PlayerEquipment() {
    }
}
