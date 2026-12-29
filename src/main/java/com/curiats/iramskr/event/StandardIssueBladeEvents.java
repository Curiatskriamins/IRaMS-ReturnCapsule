package com.curiats.iramskr.event;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.curiats.iramskr.Config;
import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.compat.PlayerEquipment;
import com.curiats.iramskr.guard.damage.DamageLock;
import com.curiats.iramskr.registry.ModEffects;
import com.curiats.iramskr.registry.ModItems;
import com.curiats.iramskr.util.Pets;
import com.curiats.iramskr.util.TrueDamage;
import com.curiats.iramskr.util.MaliciousDamageTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class StandardIssueBladeEvents {
    private static final Map<UUID, Long> GUARD_UNTIL = new ConcurrentHashMap<>();

    private static final Map<UUID, Long> BLADE_HIT_UNTIL = new ConcurrentHashMap<>();

    private static final int BLADE_ANTI_HEAL_TICKS = 100;

    private static final int REGEN_BAN_TICKS = 1200;

    private static final String TAG_MALICIOUS_ATTACKER = "iramskr_malicious_attacker";

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void recordSpecialAttacker(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer victim)
                || victim.level().isClientSide) {
            return;
        }
        Entity sourceEntity = event.getSource().getEntity();
        LivingEntity attacker = sourceEntity instanceof LivingEntity living ? living : null;
        if (attacker == null) {
            Entity direct = event.getSource().getDirectEntity();
            if (direct instanceof LivingEntity living) {
                attacker = living;
            }
        }
        if (attacker == null || attacker instanceof Player
                || !isMaliciousAttack(victim, event.getSource())) {
            return;
        }
        attacker.getPersistentData().putBoolean(TAG_MALICIOUS_ATTACKER, true);
    }

    private static boolean isMaliciousAttack(ServerPlayer victim,
            net.minecraft.world.damagesource.DamageSource source) {
        boolean bypass = source.is(DamageTypeTags.BYPASSES_ARMOR)
                || source.is(DamageTypeTags.BYPASSES_SHIELD)
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || source.is(DamageTypeTags.BYPASSES_COOLDOWN)
                || source.is(DamageTypeTags.BYPASSES_EFFECTS)
                || source.is(DamageTypeTags.BYPASSES_RESISTANCE)
                || source.is(DamageTypeTags.BYPASSES_ENCHANTMENTS);
        MinecraftServer server = victim.getServer();
        if (bypass) {
            MaliciousDamageTypes.record(server, source);
            return true;
        }
        return MaliciousDamageTypes.isBlacklisted(server, source);
    }

    private static boolean isSpecialAttacker(LivingEntity entity) {
        return entity.getPersistentData().getBoolean(TAG_MALICIOUS_ATTACKER);
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (event.isCanceled() || event.getEntity().level().isClientSide
                || event.getEntity() instanceof Player) {
            return;
        }
        LivingEntity entity = event.getEntity();
        Long until = BLADE_HIT_UNTIL.get(entity.getUUID());
        if (until != null && entity.level().getGameTime() <= until) {
            event.setAmount(event.getAmount() * 0.2F);
        }
    }

    @SubscribeEvent
    public static void onPursuitLand(LivingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof Player wielder)
                || !PlayerEquipment.holdingBlade(wielder)) {
            return;
        }
        if (event.getSource().is(TrueDamage.STANDARD_ISSUE_BLADE)
                || event.getSource().is(TrueDamage.STIGMATA_PURSUIT)) {
            return;
        }
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || target.isDeadOrDying() || target instanceof Player) {
            return;
        }
        long now = target.level().getGameTime();
        UUID id = target.getUUID();
        BLADE_HIT_UNTIL.put(id, now + BLADE_ANTI_HEAL_TICKS);
        tryStartPursuit(wielder, target, now);
    }

    public static void onLockedBladeHit(ServerPlayer wielder, LivingEntity target) {
        if (target.level().isClientSide || target.isDeadOrDying()
                || target instanceof Player || !PlayerEquipment.holdingBlade(wielder)) {
            return;
        }
        long now = target.level().getGameTime();
        BLADE_HIT_UNTIL.put(target.getUUID(), now + BLADE_ANTI_HEAL_TICKS);
        tryStartPursuit(wielder, target, now);
    }

    private static void tryStartPursuit(Player wielder, LivingEntity target, long now) {
        var data = target.getPersistentData();
        if (data.getLong(ModEffects.TAG_PURSUIT_UNTIL) > now
                || wielder.getAttackStrengthScale(0.5F) < 0.9F) {
            return;
        }
        boolean specialAttacker = isSpecialAttacker(target);
        if (!specialAttacker) {
            return;
        }
        target.invulnerableTime = 0;
        data.putInt(ModEffects.TAG_PURSUIT_ACTIVATIONS,
                data.getInt(ModEffects.TAG_PURSUIT_ACTIVATIONS) + 1);
        data.putString(ModEffects.TAG_PURSUIT_OWNER, wielder.getUUID().toString());
        data.putLong(ModEffects.TAG_PURSUIT_UNTIL, now + StigmataEvents.pursuitDurationTicks(wielder));
        target.removeEffect(ModEffects.PURSUIT.get());
        applyMaxHealthPenalty(target, now);
    }

    private static final UUID PENALTY_ID =
            UUID.fromString("b7d1e2f3-4a56-4c78-9b90-1c2d3e4f5a60");

    private static final double PENALTY_AMOUNT = -180.0D;

    private static final Map<UUID, Long> PENALTY_UNTIL = new ConcurrentHashMap<>();

    private static void applyMaxHealthPenalty(LivingEntity target, long now) {
        var attribute = target.getAttribute(Attributes.MAX_HEALTH);
        if (attribute == null) {
            return;
        }
        float allowed = target.getMaxHealth() - 1.0F;
        if (allowed <= 0.0F) {
            return;
        }
        double amount = -Math.min(-PENALTY_AMOUNT, allowed);
        if (attribute.getModifier(PENALTY_ID) == null) {
            attribute.addTransientModifier(new AttributeModifier(
                    PENALTY_ID, "iramskr:blade_penalty", amount,
                    AttributeModifier.Operation.ADDITION));
        }

        DamageLock.lockFraction(target, now, 1.0F, REGEN_BAN_TICKS, PENALTY_ID);
        PENALTY_UNTIL.put(target.getUUID(), now + REGEN_BAN_TICKS);
        target.setHealth(Math.min(target.getHealth(), target.getMaxHealth()));
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        UUID id = event.getEntity().getUUID();
        BLADE_HIT_UNTIL.remove(id);
        PENALTY_UNTIL.remove(id);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        BLADE_HIT_UNTIL.remove(id);
        PENALTY_UNTIL.remove(id);
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) {
            return;
        }
        Long until = PENALTY_UNTIL.get(entity.getUUID());
        if (until == null || entity.level().getGameTime() < until) {
            return;
        }
        PENALTY_UNTIL.remove(entity.getUUID());
        var attribute = entity.getAttribute(Attributes.MAX_HEALTH);
        if (attribute != null) {
            attribute.removeModifier(PENALTY_ID);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onGuard(LivingHurtEvent event) {
        if (!Config.EQUIPMENT_GUARD_ENABLED.get()) {
            return;
        }
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (!PlayerEquipment.wearingFullSet(player) && !PlayerEquipment.holdingBlade(player)) {
            return;
        }
        long now = player.level().getGameTime();
        Long until = GUARD_UNTIL.get(player.getUUID());
        if (until != null && now < until) {
            event.setCanceled(true);
            return;
        }
        if (player.getRandom().nextFloat() < Config.EQUIPMENT_GUARD_CHANCE.get().floatValue()) {
            GUARD_UNTIL.put(player.getUUID(), now + Config.EQUIPMENT_GUARD_TICKS.get());
            event.setCanceled(true);
        }
    }
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!Config.EQUIPMENT_BLADE_ENABLED.get()) {
            return;
        }
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide() || target.isDeadOrDying()) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof LivingEntity wielder)) {
            return;
        }
        if (!(wielder instanceof Player)) {
            return;
        }
        if (!wielder.getMainHandItem().is(ModItems.STANDARD_ISSUE_SWORD.get())) {
            return;
        }
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }
        if (Pets.isPet(target)) {
            if (target instanceof Player) {
            return;
        }
        if (wielder instanceof Player player && player.isShiftKeyDown() && Pets.isOwnedBy(target, player)) {
                event.setCanceled(true);
                float share = player.getMaxHealth()
                        * Config.EQUIPMENT_SUPPORT_HEAL_PERCENT.get().floatValue() / 100.0F;
                float floor = player.getMaxHealth()
                        * Config.EQUIPMENT_BLADE_PLAYER_FLOOR.get().floatValue() / 100.0F;
                float cost = Math.min(share, Math.max(0.0F, player.getHealth() - floor));
                if (cost <= 0.0F) {
                    return;
                }

                ServerPlayer serverPlayer =
                        (ServerPlayer) player;
                PlayerEquipment.beginPayment(serverPlayer);
                try {
                    player.setHealth(player.getHealth() - cost);
                } finally {
                    PlayerEquipment.endPayment(serverPlayer);
                }

                StandardLock.credit(serverPlayer, cost);
                target.heal(cost);
            }
            return;
        }
        if (target instanceof Player) {
            return;
        }
    }

    private StandardIssueBladeEvents() {
    }
}
