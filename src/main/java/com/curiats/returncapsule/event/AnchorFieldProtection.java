package com.curiats.returncapsule.event;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.util.AnchorField;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.living.LivingDestroyBlockEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AnchorFieldProtection {

    // ---------- prevention

    @SubscribeEvent
    public static void onMobBreakBlock(LivingDestroyBlockEvent event) {
        if (event.getEntity().level().isClientSide || isPlayerDriven(event.getEntity())) {
            return;
        }
        if (event.getEntity().level() instanceof ServerLevel level
                && AnchorField.covers(level, event.getPos().getCenter())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onMobGriefing(EntityMobGriefingEvent event) {
        Entity entity = event.getEntity();
        if (isPlayerDriven(entity) || !(entity.level() instanceof ServerLevel level)) {
            return;
        }
        if (AnchorField.covers(level, entity.position())) {
            event.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
        }
    }

    /** Mobs placing blocks inside the field (endermen and modded builders) are refused too. */
    @SubscribeEvent
    public static void onMobPlace(BlockEvent.EntityPlaceEvent event) {
        Entity entity = event.getEntity();
        if (entity == null || entity.level().isClientSide || isPlayerDriven(entity)) {
            return;
        }
        if (event.getLevel() instanceof ServerLevel level
                && AnchorField.covers(level, event.getBlockSnapshot().getPos().getCenter())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onFarmlandTrample(BlockEvent.FarmlandTrampleEvent event) {
        if (event.getEntity().level().isClientSide || isPlayerDriven(event.getEntity())) {
            return;
        }
        if (event.getLevel() instanceof ServerLevel level
                && AnchorField.covers(level, event.getPos().getCenter())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Entity source = event.getExplosion().getDirectSourceEntity();
        if (source instanceof net.minecraft.server.level.ServerPlayer player) {
            // One inventory scan for the whole explosion; the holder may only demolish their own field.
            AABB own = AnchorField.heldArea(player);
            event.getAffectedBlocks().removeIf(pos -> AnchorField.covers(level, pos.getCenter())
                    && (own == null || !own.contains(pos.getCenter())));
            return;
        }
        event.getAffectedBlocks().removeIf(pos -> AnchorField.covers(level, pos.getCenter()));
    }

    // ---------- direct Level guards (mixin callbacks)

    /** True when a mob is destroying this block inside the anchor field. */
    public static boolean shouldBlockDestruction(Level level, BlockPos pos) {
        return shouldBlockDestruction(level, pos, null);
    }

    /** Same, but attributes the attempt through the explicit breaker from destroyBlock. */
    public static boolean shouldBlockDestruction(Level level, BlockPos pos, Entity breaker) {
        if (!(level instanceof ServerLevel server) || !AnchorField.covers(server, pos.getCenter())) {
            return false;
        }
        if (breaker == null) {
            breaker = com.curiats.returncapsule.util.TickingContext.current();
        }
        return breaker instanceof LivingEntity living && !isPlayerDriven(living);
    }

    /** True when a block drop at this position was caused by a mob. */
    public static boolean shouldSuppressDrop(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server) || !AnchorField.covers(server, pos.getCenter())) {
            return false;
        }
        Entity actor = com.curiats.returncapsule.util.TickingContext.current();
        return actor instanceof LivingEntity living && !isPlayerDriven(living);
    }

    /** A player's own tick can run under a mount/vehicle in the ticking context; that is still the player's edit. */
    private static boolean isPlayerDriven(Entity actor) {
        if (actor instanceof Player) {
            return true;
        }
        if (actor == null) {
            return false;
        }
        Entity controlling = actor.getControllingPassenger();
        if (controlling instanceof Player) {
            return true;
        }
        for (Entity passenger : actor.getPassengers()) {
            if (passenger instanceof Player) {
                return true;
            }
        }
        return false;
    }

    private AnchorFieldProtection() {
    }
}
