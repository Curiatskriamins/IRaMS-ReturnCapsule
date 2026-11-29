package com.curiats.returncapsule.event;

import com.curiats.returncapsule.Config;
import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.compat.PlayerEquipment;
import com.curiats.returncapsule.mixin.LivingEntityHealthAccessor;
import com.curiats.returncapsule.registry.ModEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Standard issue set death interception: instead of dying, the wearer goes down at minus two health (so mods that treat
 * zero as death leave it alone), gets five minutes, and can come back by killing enemies or eating.
 */
@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DownedState {

    private static final int TIMER_TICKS = 6000;

    private static final int HIT_PENALTY = 20;

    private static final float KILL_GOAL = 100.0F;

    private static final float FOOD_GOAL = 200.0F;

    private static final double PET_RADIUS = 8.0D;

    private record Downed(int timer, float kills, float food, int foodLevel, float saturation) {
    }

    private static final Map<UUID, Downed> DOWNED = new ConcurrentHashMap<>();

    public static boolean isDowned(LivingEntity entity) {
        return entity.hasEffect(ModEffects.DOWNED.get());
    }

    public static boolean isDowned(Player player) {
        return isDowned((LivingEntity) player);
    }

    private static void setRawHealth(ServerPlayer player, float health) {
        player.getEntityData().set(LivingEntityHealthAccessor.returncapsule$healthData(), health);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (isDowned(player)) {
            // Real death while downed (timer or /kill): clean the state and let the death go through.
            DOWNED.remove(player.getUUID());
            player.removeEffect(ModEffects.DOWNED.get());
            return;
        }
        if (event.getSource().is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)
                || event.getSource().is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD)) {
            return;
        }
        if (!Config.EQUIPMENT_SET_ENABLED.get() || !PlayerEquipment.wearingFullSet(player)) {
            return;
        }
        event.setCanceled(true);
        enter(player);
    }

    /** Late in the damage pipeline: any hit that would have killed the wearer starts the downed state instead. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLethalDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || isDowned(player)) {
            return;
        }
        if (event.getSource().is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)
                || event.getSource().is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD)) {
            return;
        }
        if (!Config.EQUIPMENT_SET_ENABLED.get() || !PlayerEquipment.wearingFullSet(player)) {
            return;
        }
        if ((event.isCancelable() && event.isCanceled()) || DailyLastStand.isActive(player)) {
            return;
        }
        if (event.getAmount() <= 0.0F || player.getHealth() <= 0.0F
                || player.getHealth() - event.getAmount() > 0.0F) {
            return;
        }
        event.setAmount(0.0F);
        event.setCanceled(true);
        enter(player);
    }

    private static void enter(ServerPlayer player) {
        if (DOWNED.containsKey(player.getUUID())) {
            return;
        }
        DOWNED.put(player.getUUID(), new Downed(TIMER_TICKS, 0.0F, 0.0F,
                player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel()));
        player.addEffect(new MobEffectInstance(ModEffects.DOWNED.get(), TIMER_TICKS, 0, false, false, false));
        setRawHealth(player, -2.0F);
        player.invulnerableTime = 40;
        DailyLastStand.cancel(player);
        ReturnCapsuleMod.LOGGER.info("[downed] entered player={}", player.getName().getString());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Downed downed = DOWNED.get(player.getUUID());
        if (downed == null) {
            return;
        }
        DOWNED.put(player.getUUID(), new Downed(Math.max(0, downed.timer() - HIT_PENALTY),
                downed.kills(), downed.food(), downed.foodLevel(), downed.saturation()));
        player.invulnerableTime = 40;
        setRawHealth(player, -2.0F);
        event.setAmount(0.0F);
    }

    /** While their owner is downed, pets deal no damage at all. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPetDamage(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof TamableAnimal pet) || pet.getOwnerUUID() == null) {
            return;
        }
        if (DOWNED.containsKey(pet.getOwnerUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && DOWNED.containsKey(player.getUUID())) {
            event.setAmount(0.0F);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        Downed downed = DOWNED.get(player.getUUID());
        if (downed == null) {
            return;
        }
        player.getFoodData().setFoodLevel(downed.foodLevel());
        player.getFoodData().setSaturation(downed.saturation());
        setRawHealth(player, -2.0F);
        if (!player.hasEffect(ModEffects.DOWNED.get())) {
            player.addEffect(new MobEffectInstance(ModEffects.DOWNED.get(), Math.max(20, downed.timer()),
                    0, false, false, false), player);
        }
        boolean nearPet = false;
        for (TamableAnimal pet : player.level().getEntitiesOfClass(TamableAnimal.class,
                player.getBoundingBox().inflate(PET_RADIUS))) {
            if (pet.isAlive() && pet.getOwnerUUID() != null && pet.getOwnerUUID().equals(player.getUUID())) {
                nearPet = true;
                break;
            }
        }
        int timer = downed.timer();
        if (!nearPet && player.tickCount % 20 == 0) {
            timer = Math.max(0, timer - 20);
        }
        DOWNED.put(player.getUUID(), new Downed(timer, downed.kills(), downed.food(),
                downed.foodLevel(), downed.saturation()));
        if (timer <= 0) {
            if (DailyLastStand.tryTrigger(player)) {
                DOWNED.remove(player.getUUID());
                player.removeEffect(ModEffects.DOWNED.get());
                return;
            }
            die(player);
            return;
        }
        if (player.tickCount % 20 == 0) {
            int seconds = timer / 20;
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "message.returncapsule.downed_progress",
                    seconds / 60, String.format("%02d", seconds % 60),
                    (int) downed.kills(), (int) downed.food()), true);
        }
        if (downed.kills() >= KILL_GOAL || downed.food() >= FOOD_GOAL) {
            revive(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onKill(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim instanceof Player) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Downed downed = DOWNED.get(player.getUUID());
        if (downed == null || !(victim instanceof Enemy)) {
            return;
        }
        DOWNED.put(player.getUUID(), new Downed(downed.timer(), downed.kills() + victim.getMaxHealth(),
                downed.food(), downed.foodLevel(), downed.saturation()));
    }

    @SubscribeEvent
    public static void onEat(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Downed downed = DOWNED.get(player.getUUID());
        FoodProperties food = event.getItem().getFoodProperties(player);
        if (downed == null || food == null) {
            return;
        }
        float value = food.getNutrition() + food.getSaturationModifier() * food.getNutrition() * 2.0F;
        DOWNED.put(player.getUUID(), new Downed(downed.timer(), downed.kills(), downed.food() + value,
                downed.foodLevel(), downed.saturation()));
    }

    private static void revive(ServerPlayer player) {
        Downed last = DOWNED.get(player.getUUID());
        ReturnCapsuleMod.LOGGER.info("[downed] revived player={} kills={} food={}",
                player.getName().getString(),
                last == null ? -1 : last.kills(), last == null ? -1 : last.food());
        DOWNED.remove(player.getUUID());
        player.removeEffect(ModEffects.DOWNED.get());
        DailyLastStand.cancel(player);
        player.setHealth(player.getMaxHealth());
        ReturnCapsuleMod.LOGGER.info("[downed] revived player={}", player.getName().getString());
    }

    private static void die(ServerPlayer player) {
        DOWNED.remove(player.getUUID());
        player.removeEffect(ModEffects.DOWNED.get());
        player.setHealth(player.getMaxHealth());
        player.die(player.damageSources().genericKill());
    }

    // ---------- block interaction lock
    @SubscribeEvent
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && DOWNED.containsKey(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !DOWNED.containsKey(player.getUUID())) {
            return;
        }
        // Food is the revival resource: eating while aiming at a block stays allowed, all other block use is locked.
        if (player.getMainHandItem().getFoodProperties(player) != null) {
            return;
        }
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            DOWNED.remove(player.getUUID());
            player.removeEffect(ModEffects.DOWNED.get());
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && DOWNED.containsKey(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && DOWNED.containsKey(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (DOWNED.remove(player.getUUID()) != null) {
            // Raw write first: removing the marker makes isDeadOrDying() true at -2 health and skipped the heal.
            setRawHealth(player, player.getMaxHealth());
            player.removeEffect(ModEffects.DOWNED.get());
        }
    }

    private DownedState() {
    }
}
