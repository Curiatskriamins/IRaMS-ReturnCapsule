package com.curiats.iramskr.event;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.curiats.iramskr.Config;
import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.compat.PlayerEquipment;
import com.curiats.iramskr.compat.ragdoll.RagdollDownedCompat;
import com.curiats.iramskr.guard.health.DirectHealthWriteGuard;
import com.curiats.iramskr.mixin.LivingEntityHealthAccessor;
import com.curiats.iramskr.network.ModNetwork;
import com.curiats.iramskr.registry.ModEffects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DownedState {
    private static final int BASE_EXIT_HATRED = 101;

    private static final long COOLDOWN_TICKS = 3L * 60L * 20L;

    private static final String TAG_EXIT_HATRED = "iramskr_downed_exit_hatred";

    private static final String TAG_COOLDOWN_UNTIL = "iramskr_downed_cooldown_until";

    private static final Set<UUID> DOWNED = ConcurrentHashMap.newKeySet();

    public static boolean isDowned(LivingEntity entity) {
        return entity.hasEffect(ModEffects.DOWNED.get());
    }

    public static boolean isDowned(Player player) {
        return isDowned((LivingEntity) player);
    }

    private static void setRawHealth(ServerPlayer player, float health) {
        DirectHealthWriteGuard.enter();
        try {
            player.getEntityData().set(LivingEntityHealthAccessor.iramskr$healthData(), health);
        } finally {
            DirectHealthWriteGuard.exit();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (isDowned(player)) {
            if (!event.getSource().is(DamageTypes.GENERIC_KILL)
                    && !event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) {
                event.setCanceled(true);
                return;
            }
            DOWNED.remove(player.getUUID());
            player.removeEffect(ModEffects.DOWNED.get());
            player.noPhysics = player.isSpectator();
            clearDownedData(player);
            return;
        }
        if (event.getSource().is(DamageTypes.GENERIC_KILL)
                || event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)
                || DailyLastStand.isActive(player)) {
            return;
        }
        if (StigmataEvents.wearing(player) && !isOnCooldown(player)) {
            event.setCanceled(true);
            enter(player);
            return;
        }
        if (Config.EQUIPMENT_SET_ENABLED.get() && PlayerEquipment.wearingFullSet(player)
                && DailyLastStand.tryTrigger(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLethalDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || isDowned(player)) {
            return;
        }
        if (event.getSource().is(DamageTypes.GENERIC_KILL)
                || event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)
                || DailyLastStand.isActive(player)) {
            return;
        }
        if ((event.isCancelable() && event.isCanceled())
                || event.getAmount() <= 0.0F || player.getHealth() <= 0.0F
                || player.getHealth() - event.getAmount() > 0.0F) {
            return;
        }
        if (StigmataEvents.wearing(player) && !isOnCooldown(player)) {
            event.setAmount(0.0F);
            event.setCanceled(true);
            enter(player);
            return;
        }
        if (Config.EQUIPMENT_SET_ENABLED.get() && PlayerEquipment.wearingFullSet(player)
                && DailyLastStand.tryTrigger(player)) {
            event.setAmount(0.0F);
            event.setCanceled(true);
        }
    }

    private static void enter(ServerPlayer player) {
        if (!DOWNED.add(player.getUUID())) {
            return;
        }
        StigmataEvents.discardDeferredDownedHatred(player);
        player.getPersistentData().putInt(TAG_EXIT_HATRED, exitThresholdFor(player));
        player.addEffect(new MobEffectInstance(ModEffects.DOWNED.get(), Integer.MAX_VALUE,
                0, false, false, false));
        setRawHealth(player, Float.NaN);
        player.invulnerableTime = 0;
        player.noPhysics = true;
        DailyLastStand.cancel(player);
        RagdollDownedCompat.suppressPending(player);
        ModNetwork.playStigmataTotem(player);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDownedDamage(LivingDamageEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player)
                || !DOWNED.contains(player.getUUID())) {
            return;
        }
        float amount = event.getAmount();
        event.setAmount(0.0F);
        event.setCanceled(true);
        player.invulnerableTime = 0;
        setRawHealth(player, Float.NaN);
        if (amount > 0.0F && isMeleeDamage(event.getSource())) {
            StigmataEvents.onDownedMelee(player, amount);
        }
        if (StigmataEvents.hatred(player) >= exitThreshold(player)) {
            revive(player);
        }
    }

    private static boolean isMeleeDamage(DamageSource source) {
        Entity direct = source.getDirectEntity();
        if (!(direct instanceof LivingEntity) || source.getEntity() != direct) {
            return false;
        }
        return !source.is(DamageTypeTags.IS_PROJECTILE)
                && !source.is(DamageTypeTags.IS_EXPLOSION)
                && !source.is(DamageTypes.MAGIC)
                && !source.is(DamageTypes.INDIRECT_MAGIC)
                && !source.is(DamageTypes.SONIC_BOOM);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPetDamage(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof TamableAnimal pet)
                || pet.getOwnerUUID() == null) {
            return;
        }
        if (DOWNED.contains(pet.getOwnerUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && DOWNED.contains(player.getUUID())) {
            event.setAmount(0.0F);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || !DOWNED.contains(player.getUUID())) {
            return;
        }
        setRawHealth(player, Float.NaN);
        resolveVerticalCollision(player);
        if (!player.hasEffect(ModEffects.DOWNED.get())) {
            player.addEffect(new MobEffectInstance(ModEffects.DOWNED.get(), Integer.MAX_VALUE,
                    0, false, false, false), player);
        }
        if (StigmataEvents.hatred(player) >= exitThreshold(player)) {
            revive(player);
            return;
        }
        if (player.tickCount % 20 == 0) {
            int hatred = StigmataEvents.addHatred(player, 1);
            if (hatred >= exitThreshold(player)) {
                revive(player);
            }
        }
    }

    private static void revive(ServerPlayer player) {
        DOWNED.remove(player.getUUID());
        player.removeEffect(ModEffects.DOWNED.get());
        setRawHealth(player, player.getMaxHealth());
        player.noPhysics = player.isSpectator();
        StigmataEvents.applyDeferredDownedHatred(player);
        player.getPersistentData().remove(TAG_EXIT_HATRED);
        player.getPersistentData().putLong(TAG_COOLDOWN_UNTIL,
                player.level().getGameTime() + COOLDOWN_TICKS);
    }

    private static int exitThresholdFor(ServerPlayer player) {
        int current = StigmataEvents.hatred(player);
        return (int) Math.min(StigmataEvents.MAX_HATRED, (long) current + 100L);
    }

    public static void resolveVerticalCollision(Player player) {
        if (player.isSpectator() || !isDowned(player)) {
            return;
        }
        double previousY = player.yOld;
        double currentY = player.getY();
        if (Math.abs(currentY - previousY) < 1.0E-5D) {
            return;
        }
        AABB box = player.getBoundingBox();
        boolean rising = currentY > previousY;
        double height = player.getBbHeight();
        double from = rising ? previousY + height : currentY;
        double to = rising ? currentY + height : previousY;
        AABB sweep = new AABB(box.minX, from - 0.001D, box.minZ,
                box.maxX, to + 0.001D, box.maxZ);
        double floor = Double.NaN;
        double ceiling = Double.NaN;
        for (VoxelShape shape : player.level().getBlockCollisions(player, sweep)) {
            for (AABB part : shape.toAabbs()) {
                if (part.maxX <= box.minX + 1.0E-5D || part.minX >= box.maxX - 1.0E-5D
                        || part.maxZ <= box.minZ + 1.0E-5D || part.minZ >= box.maxZ - 1.0E-5D) {
                    continue;
                }
                if (rising) {
                    double previousTop = previousY + height;
                    double currentTop = currentY + height;
                    if (part.minY >= previousTop - 0.001D && part.minY <= currentTop + 0.001D
                            && (Double.isNaN(ceiling) || part.minY < ceiling)) {
                        ceiling = part.minY;
                    }
                } else if (part.maxY <= previousY + 0.001D && part.maxY > currentY - 0.001D
                        && (Double.isNaN(floor) || part.maxY > floor)) {
                    floor = part.maxY;
                }
            }
        }
        if (rising && Double.isNaN(ceiling)) {
            player.setOnGround(false);
            return;
        }
        if (!rising && Double.isNaN(floor)) {
            player.setOnGround(false);
            return;
        }
        player.setPos(player.getX(), rising ? ceiling - height : floor, player.getZ());
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, 0.0D, motion.z);
        player.fallDistance = 0.0F;
        player.setOnGround(!rising);
    }

    private static int exitThreshold(ServerPlayer player) {
        int value = player.getPersistentData().getInt(TAG_EXIT_HATRED);
        return value > 0 ? value : BASE_EXIT_HATRED;
    }

    private static boolean isOnCooldown(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        long until = data.getLong(TAG_COOLDOWN_UNTIL);
        if (until <= 0L) {
            return false;
        }
        if (player.level().getGameTime() >= until) {
            data.remove(TAG_COOLDOWN_UNTIL);
            return false;
        }
        return true;
    }

    private static void clearDownedData(ServerPlayer player) {
        player.getPersistentData().remove(TAG_EXIT_HATRED);
        StigmataEvents.discardDeferredDownedHatred(player);
    }

    @SubscribeEvent
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && DOWNED.contains(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && DOWNED.contains(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            DOWNED.remove(player.getUUID());
            player.removeEffect(ModEffects.DOWNED.get());
            player.noPhysics = player.isSpectator();
            clearDownedData(player);
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && DOWNED.contains(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && DOWNED.contains(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (DOWNED.remove(player.getUUID())) {
            revive(player);
        }
    }

    private DownedState() {
    }
}
