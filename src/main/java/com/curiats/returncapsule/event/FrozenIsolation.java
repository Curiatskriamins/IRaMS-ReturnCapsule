package com.curiats.returncapsule.event;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.guard.conversion.ConversionGuard;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDestroyBlockEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FrozenIsolation {

    public static boolean causedByFrozen(DamageSource source) {
        if (source == null) {
            return false;
        }
        return isFrozenSource(source.getEntity()) || isFrozenSource(source.getDirectEntity());
    }

    public static boolean isFrozenSource(Entity entity) {
        if (entity instanceof Mob mob) {
            return InhibitorRemains.isFrozen(mob);
        }
        if (entity instanceof Projectile projectile) {
            return isFrozenSource(projectile.getOwner());
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent event) {
        if (causedByFrozen(event.getSource())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        if (causedByFrozen(event.getSource())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosionStart(ExplosionEvent.Start event) {
        if (isFrozenSource(event.getExplosion().getExploder())
                || isFrozenSource(event.getExplosion().getDirectSourceEntity())
                || isFrozenSource(event.getExplosion().getIndirectSourceEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosionDetonate(ExplosionEvent.Detonate event) {
        if (isFrozenSource(event.getExplosion().getExploder())
                || isFrozenSource(event.getExplosion().getDirectSourceEntity())
                || isFrozenSource(event.getExplosion().getIndirectSourceEntity())) {
            event.getAffectedBlocks().clear();
            event.getAffectedEntities().clear();
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (isFrozenSource(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTrample(BlockEvent.FarmlandTrampleEvent event) {
        if (isFrozenSource(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDestroyBlock(LivingDestroyBlockEvent event) {
        if (isFrozenSource(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getEntity() instanceof Projectile projectile
                && isFrozenSource(projectile.getOwner())) {
            event.setCanceled(true);
        }
    }

    private FrozenIsolation() {
    }
}
