package com.curiats.returncapsule.event;

import com.curiats.returncapsule.Config;
import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.compat.BossBars;
import com.curiats.returncapsule.item.StandardStorageAnchorItem;
import com.curiats.returncapsule.registry.ModEffects;
import com.curiats.returncapsule.registry.ModItems;
import com.curiats.returncapsule.util.TickingContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ForcedDisplacementGuard {

    private static final int CONTROL_TICKS = 10;

    private static final float DRAIN_PER_TICK = 0.10F;

    private static final int HOSTILE_WINDOW_TICKS = 60;

    private static final double TRACE_RADIUS = 16.0D;

    private static final Map<UUID, Integer> TICKS = new ConcurrentHashMap<>();

    private static final Map<UUID, LivingEntity> SOURCES = new ConcurrentHashMap<>();

    private static final Map<UUID, Long> HOSTILE_TOUCH = new ConcurrentHashMap<>();

    private static final Map<UUID, Long> WHITELIST_UNTIL = new ConcurrentHashMap<>();

    private static final Map<UUID, LivingEntity> LAST_ATTACKER = new ConcurrentHashMap<>();

    private static final Map<UUID, Long> CONTROL_DEADLINE = new ConcurrentHashMap<>();

    private static final Map<UUID, Boolean> FROZEN = new ConcurrentHashMap<>();

    private static final Map<UUID, Long> GUARD_TICK = new ConcurrentHashMap<>();

    private static final Map<UUID, Boolean> GUARD_VALUE = new ConcurrentHashMap<>();

    private static final AtomicBoolean REPORTED_MISSING_CONTEXT = new AtomicBoolean();



    private ForcedDisplacementGuard() {
    }

    public record Trace(LivingEntity source, boolean exact) {
        public static final Trace NONE = new Trace(null, false);
    }

    public static boolean hasGuard(LivingEntity entity) {
        if (!(entity instanceof Player player)) {
            return false;
        }
        long now = player.level().getGameTime();
        Long cachedTick = GUARD_TICK.get(player.getUUID());
        if (cachedTick != null && cachedTick == now) {
            return Boolean.TRUE.equals(GUARD_VALUE.get(player.getUUID()));
        }
        boolean value = computeGuard(player, now);
        GUARD_TICK.put(player.getUUID(), now);
        GUARD_VALUE.put(player.getUUID(), value);
        return value;
    }

    private static boolean computeGuard(Player player, long now) {
        // During placeNewPlayer the server player exists before its game mode does; isSpectator would NPE there.
        if (player instanceof ServerPlayer server && server.gameMode == null) {
            return false;
        }
        if (player.isSpectator() || !Config.anchorGuardEnabled()) {
            return false;
        }
        Long allowed = WHITELIST_UNTIL.get(player.getUUID());
        if (allowed != null && now < allowed) {
            return false;
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(ModItems.STANDARD_STORAGE_ANCHOR.get()) && StandardStorageAnchorItem.guardEnabled(stack)) {
                return true;
            }
        }
        ItemStack offhand = player.getOffhandItem();
        return offhand.is(ModItems.STANDARD_STORAGE_ANCHOR.get()) && StandardStorageAnchorItem.guardEnabled(offhand);
    }

    public static boolean isFrozen(LivingEntity entity) {
        return FROZEN.containsKey(entity.getUUID());
    }

    /**
     * A server side teleport is a forced move only when it happens inside a hostile entity's own tick. Ender pearls,
     * commands, portals and the player's own teleports happen outside such a tick and stay allowed.
     */
    public static void debug(String message, Object... args) {
        if (Config.anchorGuardDebug()) {
            ReturnCapsuleMod.LOGGER.info("[guard] " + message, args);
        }
    }

    /** Counts every entity of the player's level, split by the categories the guard cares about. */
    public static int report(CommandSourceStack source, ServerPlayer player) {
        source.sendSuccess(() -> Component.literal("[guard] enabled=" + Config.anchorGuardEnabled()
                + " teleport=" + Config.anchorGuardTeleport()
                + " reflect=" + Config.anchorGuardReflect()
                + " debug=" + Config.anchorGuardDebug()), false);
        source.sendSuccess(() -> Component.literal("[guard] player hasGuard=" + hasGuard(player)
                + " control=" + TICKS.size()
                + " touches=" + HOSTILE_TOUCH.size()), false);
        ServerLevel level = player.serverLevel();
        int total = 0;
        int enemies = 0;
        int bosses = 0;
        int targeting = 0;
        for (Entity entity : level.getAllEntities()) {
            total++;
            if (entity instanceof LivingEntity living) {
                if (living instanceof Enemy) {
                    enemies++;
                }
                if (BossBars.hasBar(living)) {
                    bosses++;
                }
                if (living instanceof Mob mob && mob.getTarget() == player) {
                    targeting++;
                }
            }
        }
        int totalFinal = total;
        int enemiesFinal = enemies;
        int bossesFinal = bosses;
        int targetingFinal = targeting;
        source.sendSuccess(() -> Component.literal("[guard] level=" + level.dimension().location()
                + " entities=" + totalFinal + " enemy=" + enemiesFinal
                + " bossBar=" + bossesFinal + " targetingYou=" + targetingFinal), false);
        return totalFinal;
    }

    public static boolean itemWindowActive(ServerPlayer player) {
        Long until = WHITELIST_UNTIL.get(player.getUUID());
        return until != null && player.level().getGameTime() < until;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || !hasGuard(victim)) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || !(attacker instanceof Enemy)
                || !attacker.isAlive()) {
            return;
        }
        HOSTILE_TOUCH.put(victim.getUUID(), victim.level().getGameTime());
        LAST_ATTACKER.put(victim.getUUID(), attacker);
        if (!Config.anchorGuardReflect()) {
            return;
        }
        if (!event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR)) {
            return;
        }
        reflect(victim, attacker, event.getSource(), event.getAmount());
    }

    /** A direct health write carries no source of its own, so the last hostile attacker is the one that pays. */
    public static void reflectDirect(LivingEntity victim, float loss) {
        if (!Config.anchorGuardReflect() || loss <= 0.0F) {
            return;
        }
        LivingEntity attacker = LAST_ATTACKER.get(victim.getUUID());
        if (attacker instanceof net.minecraft.world.entity.player.Player) {
            return; // Players only ever deal their normal attack.
        }
        if (attacker == null || !attacker.isAlive() || attacker == victim) {
            return;
        }
        reflect(victim, attacker, attacker.damageSources().mobAttack(attacker), loss);
    }

    private static void reflect(LivingEntity victim, LivingEntity attacker, net.minecraft.world.damagesource.DamageSource source,
                                float amount) {
        if (!victim.isAlive() || !attacker.isAlive()) {
            return;
        }
        // True damage, but still through hurt so the mob's death handling, animation, loot and message all run.
        attacker.invulnerableTime = 0;
        if (victim.level() instanceof ServerLevel level) {
            attacker.hurt(com.curiats.returncapsule.util.TrueDamage.neutralReflect(level),
                    Math.max(amount, 0.1F));
        }
        if (attacker.isAlive() && attacker.getHealth() > attacker.getMaxHealth()) {
            attacker.setHealth(attacker.getMaxHealth());
        }
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) {
            return;
        }
        tickControl(entity);
    }

    private static void tickControl(LivingEntity candidate) {
        Integer remaining = TICKS.get(candidate.getUUID());
        if (remaining == null) {
            return;
        }
        LivingEntity source = SOURCES.get(candidate.getUUID());
        Long deadline = CONTROL_DEADLINE.get(candidate.getUUID());
        if (deadline != null && candidate.level().getGameTime() > deadline) {
            TICKS.remove(candidate.getUUID());
            SOURCES.remove(candidate.getUUID());
            CONTROL_DEADLINE.remove(candidate.getUUID());
            FROZEN.remove(candidate.getUUID());
            if (source instanceof Mob mob) {
                mob.setNoAi(false);
            }
            return;
        }
        if (source == null || source.isRemoved() || source.isDeadOrDying()) {
            TICKS.remove(candidate.getUUID());
            SOURCES.remove(candidate.getUUID());
            releaseFreeze(candidate);
            return;
        }
        if (remaining <= 0) {
            TICKS.remove(candidate.getUUID());
            SOURCES.remove(candidate.getUUID());
            CONTROL_DEADLINE.remove(candidate.getUUID());
            releaseFreeze(source);
            return;
        }
        TICKS.put(candidate.getUUID(), remaining - 1);
        source.setDeltaMovement(0.0D, 0.0D, 0.0D);
        source.hurtMarked = true;
        if (source instanceof Mob mob) {
            mob.setNoAi(true);
            FROZEN.put(source.getUUID(), true);
        } else {
            source.addEffect(new MobEffectInstance(ModEffects.SHOCK.get(), 20, 0, false, false, false));
        }
        float drain = source.getMaxHealth() * DRAIN_PER_TICK;
        float next = source.getHealth() - drain;
        source.setHealth(Math.max(0.0F, next));
        if (next <= 0.0F) {
            TICKS.remove(source.getUUID());
            SOURCES.remove(source.getUUID());
            releaseFreeze(source);
            source.die(source.damageSources().generic());
            if (!source.isRemoved()) {
                source.remove(net.minecraft.world.entity.Entity.RemovalReason.KILLED);
            }
        }
    }

    private static void releaseFreeze(LivingEntity entity) {
        if (FROZEN.remove(entity.getUUID()) != null && entity instanceof Mob mob) {
            mob.setNoAi(false);
        }
    }

    @SubscribeEvent
    public static void onServerTick(net.minecraftforge.event.TickEvent.ServerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END
                || event.getServer().getTickCount() % 20 != 0) {
            return;
        }
        java.util.Iterator<java.util.Map.Entry<UUID, Long>> iterator = CONTROL_DEADLINE.entrySet().iterator();
        while (iterator.hasNext()) {
            java.util.Map.Entry<UUID, Long> entry = iterator.next();
            LivingEntity source = SOURCES.get(entry.getKey());
            if (source == null) {
                iterator.remove();
                continue;
            }
            if (source.level().getGameTime() <= entry.getValue()) {
                continue;
            }
            iterator.remove();
            TICKS.remove(entry.getKey());
            SOURCES.remove(entry.getKey());
            if (FROZEN.remove(entry.getKey()) != null && source instanceof Mob mob) {
                mob.setNoAi(false);
            }
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        UUID id = entity.getUUID();
        TICKS.remove(id);
        SOURCES.remove(id);
        CONTROL_DEADLINE.remove(id);
        HOSTILE_TOUCH.remove(id);
        WHITELIST_UNTIL.remove(id);
        LAST_ATTACKER.remove(id);
        GUARD_TICK.remove(id);
        GUARD_VALUE.remove(id);
        com.curiats.returncapsule.util.Pets.forget(id);
        releaseFreeze(entity);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        TICKS.remove(id);
        SOURCES.remove(id);
        CONTROL_DEADLINE.remove(id);
        HOSTILE_TOUCH.remove(id);
        WHITELIST_UNTIL.remove(id);
        LAST_ATTACKER.remove(id);
        FROZEN.remove(id);
        GUARD_TICK.remove(id);
        GUARD_VALUE.remove(id);
        com.curiats.returncapsule.util.Pets.forget(id);
    }

    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }
        var id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(event.getItemStack().getItem());
        if (id != null && Config.anchorGuardWhitelisted(id.toString())) {
            WHITELIST_UNTIL.put(player.getUUID(), player.level().getGameTime() + 40L);
        }
    }
}
