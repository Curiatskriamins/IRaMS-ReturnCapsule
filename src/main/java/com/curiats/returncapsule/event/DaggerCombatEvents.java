package com.curiats.returncapsule.event;

import com.curiats.returncapsule.Config;
import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.compat.BossBars;
import com.curiats.returncapsule.item.AdvancedDaggerItem;
import com.curiats.returncapsule.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Kill aura sweep, the hidden neurotoxin and its execution rule. */
@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DaggerCombatEvents {

    private static final String TAG_TOXIN_UNTIL = "returncapsule_dagger_toxin_until";

    private static final Map<UUID, Long> TOXIN_UNTIL = new ConcurrentHashMap<>();

    private static final Map<UUID, Integer> TOXIN_HITS = new ConcurrentHashMap<>();

    private static final Map<UUID, Float> TOXIN_DRAINED = new ConcurrentHashMap<>();

    private static final String TAG_TOXIN_HITS = "returncapsule_dagger_toxin_hits";

    private static final String TAG_DRAINED = "returncapsule_dagger_toxin_drained";

    private static final java.util.UUID DRAIN_ID =
            java.util.UUID.fromString("e5a1c7d2-3f4b-4a6e-9b8c-2d7f1a6c4e90");

    private static final int HITS_PER_DRAIN = 20;

    /** Last time the player used an item or right clicked a block; a swing right after that is not an attack. */
    private static final Map<java.util.UUID, Long> LAST_RIGHT_CLICK = new ConcurrentHashMap<>();

    private static void markRightClick(net.minecraft.world.entity.player.Player player) {
        if (player != null) {
            LAST_RIGHT_CLICK.put(player.getUUID(), player.level().getGameTime());
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        markRightClick(event.getEntity());
    }

    @SubscribeEvent
    public static void onRightClickItem(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem event) {
        markRightClick(event.getEntity());
    }

    @SubscribeEvent
    public static void onRightClickEntity(net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract event) {
        markRightClick(event.getEntity());
    }

    private DaggerCombatEvents() {
    }

    public static boolean holdingDagger(LivingEntity entity) {
        return entity.getMainHandItem().is(ModItems.ADVANCED_DAGGER.get());
    }

    /** Called from the swing packet mixin; aura on means every swing sweeps, even through walls and air. */
    public static void onSwing(ServerPlayer player) {
        // Right clicking a block/item also sends one animation packet; consume only that swing.
        Long lastUse = LAST_RIGHT_CLICK.remove(player.getUUID());
        if (lastUse != null && player.level().getGameTime() - lastUse <= 1L) {
            return;
        }
        ItemStack main = player.getMainHandItem();
        if (!(main.getItem() instanceof AdvancedDaggerItem) || AdvancedDaggerItem.corrosionMode(main)
                || !AdvancedDaggerItem.auraEnabled(main)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        double radius = Config.daggerAuraRadius();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(radius))) {
            if (target == player || target.isDeadOrDying() || target.isSpectator()
                    || !(target instanceof Enemy)
                    || target.distanceToSqr(player) > radius * radius) {
                continue;
            }
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().playerAttack(player), (float) Config.daggerAuraDamage());
        }
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getTarget() == player) {
            return;
        }
        ItemStack main = player.getMainHandItem();
        if (!(main.getItem() instanceof AdvancedDaggerItem)) {
            return;
        }
        // Infinite attack speed only works if the target's vanilla invulnerability frame is cleared before the hit.
        // Players keep their normal invulnerability frames: only mobs get the no-cooldown treatment.
        if (event.getTarget() instanceof LivingEntity living
                && !(living instanceof net.minecraft.world.entity.player.Player)) {
            living.invulnerableTime = 0;
        }
        if (AdvancedDaggerItem.corrosionMode(main)) {
            // Corrosion mode: no ordinary hit; hostile targets lose a point of max health and gain the mark.
            if (event.getTarget() instanceof LivingEntity living && living instanceof Enemy
                    && !com.curiats.returncapsule.util.Pets.isPet(living)) {
                event.setCanceled(true);
                if (living.distanceToSqr(player) > 12.25D && !player.hasLineOfSight(living)) {
                    return; // The extra 30 blocks of reach must not shoot through walls.
                }
                StructuralCorrosionEvents.applyCorrosionHit(player, living);
            }
            return;
        }
        if (AdvancedDaggerItem.auraEnabled(main)) {
            // The aura sweep handles the damage for this swing instead of a single target hit.
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || target.isDeadOrDying()) {
            return;
        }
        // Players are never part of the dagger's execution loop.
        if (target instanceof net.minecraft.world.entity.player.Player) {
            return;
        }
        long now = target.level().getGameTime();
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)
                || player == target
                || !holdingDagger(player)
                || AdvancedDaggerItem.corrosionMode(player.getMainHandItem())
                || !(target instanceof net.minecraft.world.entity.monster.Enemy)) {
            return;
        }
        if (bossImmune(target)) {
            return;
        }
        java.util.UUID id = target.getUUID();
        CompoundTag data = target.getPersistentData();
        long persistedEnd = data.getLong(TAG_TOXIN_UNTIL);
        if (persistedEnd > now) {
            TOXIN_UNTIL.merge(id, persistedEnd, Math::max);
        }
        TOXIN_HITS.putIfAbsent(id, data.getInt(TAG_TOXIN_HITS));
        TOXIN_DRAINED.putIfAbsent(id, data.getFloat(TAG_DRAINED));
        long end = Math.max(now, TOXIN_UNTIL.getOrDefault(id, 0L)) + Config.daggerToxinTicks();
        TOXIN_UNTIL.put(id, end);
        data.putLong(TAG_TOXIN_UNTIL, end);
        int hits = TOXIN_HITS.merge(id, 1, Integer::sum);
        target.getPersistentData().putInt(TAG_TOXIN_HITS, hits);
        TOXIN_DRAINED.putIfAbsent(id, target.getPersistentData().getFloat(TAG_DRAINED));
        if (hits >= HITS_PER_DRAIN) {
            TOXIN_HITS.put(id, 0);
            target.getPersistentData().putInt(TAG_TOXIN_HITS, 0);
            drainTenPercent(target);
        }
    }

    /** Every 20th neurotoxin hit removes ten percent of the current max health while the toxin lasts. */
    private static void drainTenPercent(LivingEntity target) {
        var attribute = target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (attribute == null) {
            return;
        }
        float current = target.getMaxHealth();
        float amount = Math.min(Math.max(1.0F, current * 0.10F), current - 1.0F);
        if (amount <= 0.0F) {
            return;
        }
        float total = TOXIN_DRAINED.getOrDefault(target.getUUID(), 0.0F) + amount;
        TOXIN_DRAINED.put(target.getUUID(), total);
        target.getPersistentData().putFloat(TAG_DRAINED, total);
        attribute.removeModifier(DRAIN_ID);
        attribute.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                DRAIN_ID, "returncapsule:dagger_toxin_drain", -total,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION));
        if (target.getHealth() > target.getMaxHealth()) {
            target.setHealth(target.getMaxHealth());
        }
    }

    @SubscribeEvent
    public static void onLivingTick(net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent event) {
        if (event.getEntity().level().isClientSide || event.getEntity().tickCount % 20 != 0) {
            return;
        }
        LivingEntity living = event.getEntity();
        CompoundTag data = living.getPersistentData();
        if (!data.contains(TAG_TOXIN_UNTIL) || data.getLong(TAG_TOXIN_UNTIL) > living.level().getGameTime()) {
            return;
        }
        var attribute = living.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (attribute != null) {
            attribute.removeModifier(DRAIN_ID);
        }
        data.remove(TAG_TOXIN_UNTIL);
        data.remove(TAG_DRAINED);
        TOXIN_DRAINED.remove(living.getUUID());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        long now = event.getServer().overworld().getGameTime();
        TOXIN_UNTIL.entrySet().removeIf(entry -> {
            if (entry.getValue() >= now) {
                return false;
            }
            // Toxin ended: the max health reduction was temporary, the 20 hit counter stays.
            for (ServerLevel level : event.getServer().getAllLevels()) {
                Entity entity = level.getEntity(entry.getKey());
                if (entity instanceof LivingEntity living) {
                    var attribute = living.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
                    if (attribute != null) {
                        attribute.removeModifier(DRAIN_ID);
                    }
                    living.getPersistentData().remove(TAG_DRAINED);
                    living.getPersistentData().remove(TAG_TOXIN_UNTIL);
                }
            }
            TOXIN_DRAINED.remove(entry.getKey());
            return true;
        });
    }

    @SubscribeEvent
    public static void onDeath(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
        java.util.UUID id = event.getEntity().getUUID();
        TOXIN_UNTIL.remove(id);
        TOXIN_HITS.remove(id);
        TOXIN_DRAINED.remove(id);
        CompoundTag data = event.getEntity().getPersistentData();
        data.remove(TAG_TOXIN_UNTIL);
        data.remove(TAG_TOXIN_HITS);
        data.remove(TAG_DRAINED);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_RIGHT_CLICK.remove(event.getEntity().getUUID());
        TOXIN_UNTIL.remove(event.getEntity().getUUID());
    }

    private static boolean bossImmune(LivingEntity target) {
        if (!Config.daggerBossToxinImmune()) {
            return false;
        }
        if (BossBars.hasBar(target)) {
            return true;
        }
        var id = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(target.getType());
        return id != null && Config.anchorGuardBoss(id.toString());
    }
}
