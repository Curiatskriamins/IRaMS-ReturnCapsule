package com.curiats.returncapsule.event;

import com.curiats.returncapsule.util.NewOrderStorage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDestroyBlockEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = com.curiats.returncapsule.ReturnCapsuleMod.MODID,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class NewOrderEvents {

    private static final int FOLLOW_DISTANCE = 8;
    private static final int TELEPORT_DISTANCE = 32;
    private static final int TELEPORT_COOLDOWN_TICKS = 600;
    private static final double ENGAGE_RADIUS = 16.0D;

    private static final java.util.Map<UUID, Long> TELEPORT_READY = new java.util.concurrent.ConcurrentHashMap<>();

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) {
            return;
        }
        Entity attacker = rootAttacker(event.getSource().getEntity());
        if (NewOrderStorage.isSummon(attacker) && isProtectedTarget(victim)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) {
            return;
        }
        Entity attacker = rootAttacker(event.getSource().getEntity());

        if (NewOrderStorage.isSummon(attacker) && isProtectedTarget(victim)) {
            event.setCanceled(true);
            return;
        }
        if (NewOrderStorage.isSummon(victim)) {
            if (attacker instanceof ServerPlayer owner
                    && owner.getUUID().equals(NewOrderStorage.ownerOf(victim))) {
                event.setCanceled(true);
                return;
            }
            if (attacker instanceof LivingEntity living && !isProtectedTarget(living)) {
                victim.setLastHurtByMob(living);
                if (victim instanceof Mob mob) {
                    mob.setTarget(living);
                }
            }
        }
        if (attacker instanceof ServerPlayer owner) {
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

    private static boolean isProtectedTarget(LivingEntity entity) {
        if (entity instanceof Player) {
            return true;
        }
        if (entity instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null) {
            return true;
        }
        if (com.curiats.returncapsule.util.Pets.isPet(entity)) {
            return true;
        }
        return !(entity instanceof Enemy) && entity.getType().getCategory() != MobCategory.MONSTER;
    }

    private static Entity rootAttacker(Entity source) {
        Entity current = source;
        for (int depth = 0; depth < 4 && current != null; depth++) {
            if (!(current instanceof Projectile projectile) || projectile.getOwner() == null) {
                break;
            }
            current = projectile.getOwner();
        }
        return current;
    }

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !NewOrderStorage.isSummon(mob)) {
            return;
        }
        if (event.getNewTarget() == null) {
            LivingEntity desired = NewOrderStorage.desiredTarget(mob);
            if (desired != null && desired.isAlive() && !NewOrderStorage.isSummon(desired)) {
                event.setNewTarget(desired);
            }
            return;
        }
        LivingEntity target = event.getNewTarget();
        if (isProtectedTarget(target)) {
            event.setNewTarget(null);
            return;
        }
        LivingEntity owner = ownerPlayer(mob, NewOrderStorage.ownerOf(mob));
        if (owner == null) {
            event.setNewTarget(null);
            return;
        }
        boolean allowed = !NewOrderStorage.isSummon(target)
                && (isHostile(target)
                || target == mob.getLastHurtByMob()
                || target == owner.getLastHurtMob()
                || target == owner.getLastHurtByMob()
                || NewOrderStorage.isOwnerTarget(owner, target));
        if (allowed) {
            return;
        }
        LivingEntity desired = NewOrderStorage.desiredTarget(mob);
        if (desired != null && desired.isAlive() && !NewOrderStorage.isSummon(desired)) {
            event.setNewTarget(desired);
        } else {
            event.setNewTarget(null);
        }
    }

    private static boolean isHostile(LivingEntity entity) {
        return entity instanceof Enemy || entity.getType().getCategory() == MobCategory.MONSTER;
    }

    private static LivingEntity findHostile(ServerLevel level, Mob mob) {
        net.minecraft.world.phys.AABB box = mob.getBoundingBox().inflate(ENGAGE_RADIUS);
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (candidate == mob || candidate instanceof Player
                    || NewOrderStorage.isSummon(candidate) || !isHostile(candidate)) {
                continue;
            }
            double distance = mob.distanceToSqr(candidate);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = candidate;
            }
        }
        return best;
    }

    @SubscribeEvent
    public static void onEffectAdded(net.minecraftforge.event.entity.living.MobEffectEvent.Added event) {
        net.minecraft.world.effect.MobEffectInstance instance = event.getEffectInstance();
        if (instance == null
                || instance.getEffect() != com.curiats.returncapsule.registry.ModEffects.ORDER_MARK.get()) {
            return;
        }
        if (event.getEntity().level() instanceof ServerLevel level) {
            NewOrderStorage.syncMark(level, event.getEntity(), instance);
        }
    }

    @SubscribeEvent
    public static void onServerTick(net.minecraftforge.event.TickEvent.ServerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END
                || event.getServer().getTickCount() % 40 != 0) {
            return;
        }
        for (ServerLevel level : event.getServer().getAllLevels()) {
            if (level.players().isEmpty()) {
                continue;
            }
            for (ServerPlayer viewer : level.players()) {
                net.minecraft.world.phys.AABB box = viewer.getBoundingBox().inflate(64.0D);
                for (LivingEntity marked : level.getEntitiesOfClass(LivingEntity.class, box)) {
                    if (marked == viewer) {
                        continue;
                    }
                    NewOrderStorage.syncMark(level, marked,
                            marked.getEffect(com.curiats.returncapsule.registry.ModEffects.ORDER_MARK.get()));
                }
            }
        }
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void onLethal(net.minecraftforge.event.entity.living.LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || !NewOrderStorage.isSpecial(victim)) {
            return;
        }
        if (event.getAmount() < victim.getHealth()) {
            return;
        }
        event.setCanceled(true);
        if (!(victim.level() instanceof ServerLevel level)) {
            return;
        }
        net.minecraft.world.item.ItemStack crystal = NewOrderStorage.createCrystal(victim);
        if (!crystal.isEmpty()) {
            crystal.setDamageValue(crystal.getMaxDamage() - 1);
        }
        ServerPlayer owner = ownerPlayer(victim, NewOrderStorage.ownerOf(victim));
        if (owner != null && !crystal.isEmpty()) {
            if (!owner.getInventory().add(crystal)) {
                owner.drop(crystal, false);
            }
            NewOrderStorage.clearActive(owner, victim.getUUID());
            NewOrderStorage.clearMark(owner);
        }
        com.curiats.returncapsule.guard.conversion.ConversionGuard.runBypassed(victim::discard);
    }

    @SubscribeEvent
    public static void onSummonKill(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || victim instanceof Player) {
            return;
        }
        Entity killer = event.getSource().getEntity();
        if (!NewOrderStorage.isSummon(killer) || NewOrderStorage.isTemporary(killer)) {
            return;
        }
        ServerPlayer owner = ownerPlayer(killer, NewOrderStorage.ownerOf(killer));
        if (owner == null) {
            return;
        }
        net.minecraft.world.item.ItemStack crystal = NewOrderStorage.createCrystal(victim);
        if (crystal.isEmpty()) {
            return;
        }
        NewOrderStorage.addSpecialRecord(owner,
                crystal.getTag().getCompound(NewOrderStorage.TAG_ENTITY));
        NewOrderStorage.spawnTemporary(owner, crystal, victim.position());
    }

    @SubscribeEvent
    public static void onDrops(net.minecraftforge.event.entity.living.LivingDropsEvent event) {
        if (NewOrderStorage.isTemporary(event.getEntity())) {
            event.getDrops().clear();
        }
    }

    @SubscribeEvent
    public static void onExperience(
            net.minecraftforge.event.entity.living.LivingExperienceDropEvent event) {
        if (NewOrderStorage.isTemporary(event.getEntity())) {
            event.setDroppedExperience(0);
        }
    }

    @SubscribeEvent
    public static void onItemExpire(net.minecraftforge.event.entity.item.ItemExpireEvent event) {
        if (event.getEntity().getPersistentData().getBoolean(NewOrderStorage.TAG_FLOATING)) {
            event.getEntity().getPersistentData().remove(NewOrderStorage.TAG_FLOATING);
            event.setExtraLife(NewOrderStorage.FLOATING_LIFETIME_TICKS - 6000);
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide() || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND
                || !event.getItemStack().isEmpty()
                || !(event.getEntity() instanceof ServerPlayer player)
                || !(event.getTarget() instanceof LivingEntity target)
                || target instanceof Player
                || NewOrderStorage.isExcluded(target.getType())
                || !NewOrderStorage.isArchivable(target)) {
            return;
        }
        event.setCanceled(true);
        if (com.curiats.returncapsule.util.Pets.isPet(target)) {
            event.setCancellationResult(net.minecraft.world.InteractionResult.FAIL);
            return;
        }
        net.minecraft.world.item.ItemStack crystal = NewOrderStorage.createCrystal(target);
        if (crystal.isEmpty()) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "message.returncapsule.new_order.failed"), true);
            event.setCancellationResult(net.minecraft.world.InteractionResult.FAIL);
            return;
        }
        if (!player.getInventory().add(crystal)) {
            player.drop(crystal, false);
        }
        NewOrderStorage.clearActive(player, target.getUUID());
        NewOrderStorage.clearMark(player);
        com.curiats.returncapsule.guard.conversion.ConversionGuard.runBypassed(target::discard);
        event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
    }

    @SubscribeEvent
    public static void onControlledAttack(net.minecraftforge.event.entity.player.AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !(player.getVehicle() instanceof Mob mob)
                || !com.curiats.returncapsule.util.NewOrderControl.isControlling(player, mob)) {
            return;
        }
        event.setCanceled(true);
        if (event.getTarget() instanceof LivingEntity target) {
            mob.setTarget(target);
        }
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void onControlledImmune(LivingAttackEvent event) {
        if (event.getEntity() instanceof Player player
                && player.getVehicle() instanceof Mob mob
                && com.curiats.returncapsule.util.NewOrderControl.isControlling(player, mob)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityJoin(net.minecraftforge.event.entity.EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Mob mob)
                || NewOrderStorage.isSummon(mob)) {
            return;
        }
        if (!(mob instanceof OwnableEntity ownable)) {
            return;
        }
        LivingEntity owner = ownable.getOwner();
        if (owner == null || !NewOrderStorage.isSummon(owner)) {
            return;
        }
        UUID ownerId = NewOrderStorage.ownerOf(owner);
        ServerPlayer player = ownerId == null || mob.level().getServer() == null ? null
                : mob.level().getServer().getPlayerList().getPlayer(ownerId);
        if (player != null) {
            NewOrderStorage.adopt(player, mob);
        }
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void onSummonFriendlyFire(LivingAttackEvent event) {
        if (NewOrderStorage.isSummon(event.getEntity())
                && NewOrderStorage.isSummon(event.getSource().getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void onVehicleSelfHit(LivingAttackEvent event) {
        if (event.getSource().getEntity() instanceof Mob attacker
                && event.getEntity().getVehicle() == attacker) {
            event.setCanceled(true);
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
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (NewOrderStorage.isSummon(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTrample(BlockEvent.FarmlandTrampleEvent event) {
        if (NewOrderStorage.isSummon(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        boolean summonSource = NewOrderStorage.isSummon(event.getExplosion().getExploder())
                || NewOrderStorage.isSummon(rootAttacker(event.getExplosion().getDirectSourceEntity()))
                || NewOrderStorage.isSummon(rootAttacker(event.getExplosion().getIndirectSourceEntity()));
        if (!summonSource) {
            return;
        }
        event.getAffectedBlocks().clear();
        event.getAffectedEntities().removeIf(entity ->
                entity instanceof LivingEntity living && isProtectedTarget(living));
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
            ServerPlayer ownerPlayer = ownerPlayer(event.getEntity(), owner);
            NewOrderStorage.clearActive(ownerPlayer, event.getEntity().getUUID());
            NewOrderStorage.clearMark(ownerPlayer);
        }
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (!NewOrderStorage.isSummon(event.getEntity())) {
            return;
        }
        if (NewOrderStorage.isTemporary(event.getEntity())
                && event.getEntity().level().getGameTime() >= NewOrderStorage.tempUntil(event.getEntity())) {
            expireTemporary(event.getEntity());
            return;
        }
        if (event.getEntity().tickCount % 10 != 0) {
            return;
        }
        if (event.getEntity() instanceof Mob tickingMob
                && tickingMob.getTarget() instanceof Player) {
            LivingEntity desired = NewOrderStorage.desiredTarget(tickingMob);
            tickingMob.setTarget(desired != null && desired.isAlive()
                    && !NewOrderStorage.isSummon(desired) ? desired : null);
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
        if (mob.level() instanceof ServerLevel level) {
            LivingEntity prey = findHostile(level, mob);
            if (prey != null) {
                NewOrderStorage.setDesiredTarget(mob, prey);
                mob.setTarget(prey);
                return;
            }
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

    private static void expireTemporary(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        ServerPlayer owner = ownerPlayer(entity, NewOrderStorage.ownerOf(entity));
        net.minecraft.world.item.ItemStack crystal = NewOrderStorage.createCrystal(entity);
        if (owner != null && !crystal.isEmpty()) {
            if (!owner.getInventory().add(crystal)) {
                net.minecraft.world.entity.item.ItemEntity item = new net.minecraft.world.entity.item.ItemEntity(
                        level, entity.getX(), entity.getY(), entity.getZ(), crystal);
                item.setNoGravity(true);
                item.setDeltaMovement(0.0D, 0.0D, 0.0D);
                item.getPersistentData().putBoolean(NewOrderStorage.TAG_FLOATING, true);
                level.addFreshEntity(item);
            }
            NewOrderStorage.clearMark(owner);
        }
        com.curiats.returncapsule.guard.conversion.ConversionGuard.runBypassed(entity::discard);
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
