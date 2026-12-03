package com.curiats.returncapsule.event;

import com.curiats.returncapsule.util.NewOrderStorage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDestroyBlockEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = com.curiats.returncapsule.ReturnCapsuleMod.MODID,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class NewOrderEvents {

    private static final int FOLLOW_DISTANCE = 8;
    private static final int TELEPORT_DISTANCE = 32;
    private static final int TELEPORT_COOLDOWN_TICKS = 600;

    private static final java.util.Map<UUID, Long> TELEPORT_READY = new java.util.concurrent.ConcurrentHashMap<>();

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) {
            return;
        }
        if (NewOrderStorage.isSummon(victim)
                && event.getSource().getEntity() instanceof ServerPlayer owner
                && owner.getUUID().equals(NewOrderStorage.ownerOf(victim))) {
            event.setCanceled(true);
            return;
        }
        if (NewOrderStorage.isSummon(victim)) {
            Entity attacker = event.getSource().getEntity();
            if (attacker instanceof LivingEntity living) {
                victim.setLastHurtByMob(living);
                if (victim instanceof Mob mob) {
                    mob.setTarget(living);
                }
            }
        }
        if (NewOrderStorage.isSummon(event.getSource().getEntity())) {
            UUID owner = NewOrderStorage.ownerOf(event.getSource().getEntity());
            if (owner != null && victim.getUUID().equals(owner)) {
                event.setCanceled(true);
                return;
            }
            ServerPlayer ownerPlayer = ownerPlayer(victim, owner);
            if (ownerPlayer != null && com.curiats.returncapsule.util.Pets.isOwnedBy(victim, ownerPlayer)) {
                event.setCanceled(true);
                return;
            }
        }
        if (event.getSource().getEntity() instanceof ServerPlayer owner) {
            UUID summonId = NewOrderStorage.active(owner);
            if (summonId != null && victim != owner) {
                NewOrderStorage.markOwnerTarget(owner, victim);
                Entity summon = summon(owner, summonId);
                if (summon instanceof Mob mob) {
                    mob.setTarget(victim);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !NewOrderStorage.isSummon(mob)) {
            return;
        }
        if (event.getNewTarget() == null) {
            return;
        }
        LivingEntity owner = ownerPlayer(mob, NewOrderStorage.ownerOf(mob));
        if (owner == null) {
            event.setNewTarget(null);
            return;
        }
        LivingEntity target = event.getNewTarget();
        boolean allowed = target == mob.getLastHurtByMob()
                || target == owner.getLastHurtMob()
                || target == owner.getLastHurtByMob()
                || NewOrderStorage.isOwnerTarget(owner, target);
        if (!allowed) {
            event.setNewTarget(null);
        }
    }

    @SubscribeEvent
    public static void onGriefing(EntityMobGriefingEvent event) {
        if (NewOrderStorage.isSummon(event.getEntity())) {
            event.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onDestroyBlock(LivingDestroyBlockEvent event) {
        if (NewOrderStorage.isSummon(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Entity summon = NewOrderStorage.findActive(player);
            if (summon != null && !summon.isRemoved()) {
                final Entity lost = summon;
                com.curiats.returncapsule.guard.conversion.ConversionGuard
                        .runBypassed(lost::discard);
            }
            NewOrderStorage.clearActive(player);
            NewOrderStorage.clearOwnerTarget(player);
            TELEPORT_READY.remove(player.getUUID());
        }
        if (!NewOrderStorage.isSummon(event.getEntity())) {
            return;
        }
        UUID owner = NewOrderStorage.ownerOf(event.getEntity());
        if (owner != null) {
            NewOrderStorage.clearActive(ownerPlayer(event.getEntity(), owner), event.getEntity().getUUID());
        }
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (!NewOrderStorage.isSummon(event.getEntity()) || event.getEntity().tickCount % 10 != 0) {
            return;
        }
        if (event.getEntity().isRemoved() || event.getEntity().isDeadOrDying()) {
            UUID owner = NewOrderStorage.ownerOf(event.getEntity());
            if (owner != null) {
                NewOrderStorage.forget(owner);
            }
            return;
        }
        if (!(event.getEntity() instanceof Mob mob)) {
            return;
        }
        UUID ownerId = NewOrderStorage.ownerOf(mob);
        if (ownerId == null || mob.level().getServer() == null) {
            return;
        }
        ServerPlayer owner = mob.level().getServer().getPlayerList().getPlayer(ownerId);
        if (owner == null || owner.isDeadOrDying()) {
            return;
        }
        if (mob.getTarget() != null) {
            return;
        }
        double distance = mob.distanceToSqr(owner);
        if (distance <= (double) FOLLOW_DISTANCE * FOLLOW_DISTANCE) {
            return;
        }
        long now = mob.level().getGameTime();
        Long ready = TELEPORT_READY.get(mob.getUUID());
        boolean canTeleport = ready == null || now >= ready;
        if (distance >= (double) TELEPORT_DISTANCE * TELEPORT_DISTANCE && canTeleport) {
            teleport(mob, owner);
            TELEPORT_READY.put(mob.getUUID(), now + TELEPORT_COOLDOWN_TICKS);
            return;
        }
        mob.getNavigation().moveTo(owner, 1.0D);
        if (mob.getNavigation().isDone() && distance > 16.0D * 16.0D && canTeleport) {
            teleport(mob, owner);
            TELEPORT_READY.put(mob.getUUID(), now + TELEPORT_COOLDOWN_TICKS);
        }
    }

    private static void teleport(Mob mob, ServerPlayer owner) {
        double x = owner.getX() + mob.getRandom().nextDouble() * 2.0D - 1.0D;
        double z = owner.getZ() + mob.getRandom().nextDouble() * 2.0D - 1.0D;
        if (mob.level() == owner.level()) {
            mob.teleportTo(x, owner.getY(), z);
        } else if (owner.level() instanceof ServerLevel level) {
            mob.teleportTo(level, x, owner.getY(), z, java.util.Set.of(), owner.getYRot(), 0.0F);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        NewOrderStorage.forget(event.getEntity().getUUID());
        NewOrderStorage.clearOwnerTarget(event.getEntity());
        TELEPORT_READY.remove(event.getEntity().getUUID());
    }

    private static ServerPlayer ownerPlayer(Entity entity, UUID owner) {
        if (owner == null || !(entity.level() instanceof ServerLevel level)) {
            return null;
        }
        Entity found = level.getEntity(owner);
        return found instanceof ServerPlayer player ? player : null;
    }

    private static Entity summon(ServerPlayer owner, UUID summonId) {
        if (!(owner.level() instanceof ServerLevel level)) {
            return null;
        }
        return level.getEntity(summonId);
    }

    private NewOrderEvents() {
    }
}
