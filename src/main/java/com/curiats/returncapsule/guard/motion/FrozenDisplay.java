package com.curiats.returncapsule.guard.motion;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.curiats.returncapsule.compat.SlashBladeLock;
import com.curiats.returncapsule.guard.conversion.ConversionGuard;
import com.curiats.returncapsule.util.NewOrderStorage;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

public final class FrozenDisplay {

    private record Display(Entity copy, boolean wasInvisible, UUID target) {
    }

    public static final String TAG_DISPLAY = "returncapsule_frozen_display";

    private static final Map<UUID, Display> DISPLAYS = new HashMap<>();

    private static boolean spawning;

    public static void spawn(Mob mob) {
        if (!(mob.level() instanceof ServerLevel level) || DISPLAYS.containsKey(mob.getUUID())) {
            return;
        }
        CompoundTag tag = mob.saveWithoutId(new CompoundTag());
        ResourceLocation type =
                BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        if (type != null) {
            tag.putString("id", type.toString());
        }
        tag.remove("UUID");
        tag.remove("Passengers");
        Entity copy = EntityType.loadEntityRecursive(tag, level, entity -> entity);
        if (copy == null) {
            return;
        }
        copy.setUUID(UUID.randomUUID());
        copy.moveTo(mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), mob.getXRot());
        if (copy instanceof Mob displayMob) {
            displayMob.setNoAi(true);
        }
        copy.setSilent(true);
        copy.setNoGravity(true);
        copy.setDeltaMovement(0.0D, 0.0D, 0.0D);
        if (copy instanceof LivingEntity living) {
            living.removeAllEffects();
        }
        CompoundTag forge = copy.getPersistentData();
        forge.remove(NewOrderStorage.TAG_OWNER);
        forge.remove(NewOrderStorage.TAG_SUMMON);
        forge.putBoolean(TAG_DISPLAY, true);
        spawning = true;
        try {
            ConversionGuard.runBypassed(() -> level.addFreshEntity(copy));
        } finally {
            spawning = false;
        }
        copy.ejectPassengers();
        if (copy.isRemoved()) {
            return;
        }
        UUID target = mob.getTarget() == null ? null : mob.getTarget().getUUID();
        boolean wasInvisible = mob.isInvisible();
        mob.setInvisible(true);
        DISPLAYS.put(mob.getUUID(), new Display(copy, wasInvisible, target));
    }

    public static void sync(Mob mob) {
        Display display = DISPLAYS.get(mob.getUUID());
        if (display == null) {
            return;
        }
        Entity copy = display.copy();
        if (copy == null || copy.isRemoved()) {
            DISPLAYS.remove(mob.getUUID());
            mob.setInvisible(display.wasInvisible());
            return;
        }
        copy.moveTo(mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), mob.getXRot());
        copy.setDeltaMovement(0.0D, 0.0D, 0.0D);
        mob.setInvisible(true);
    }

    public static void release(Mob mob) {
        Display display = DISPLAYS.remove(mob.getUUID());
        if (display == null) {
            return;
        }
        Entity copy = display.copy();
        if (copy != null && !copy.isRemoved()) {
            if (mob.level() instanceof ServerLevel level) {
                for (ServerPlayer player : level.players()) {
                    SlashBladeLock.clearTargetIf(player, copy);
                }
            }
            ConversionGuard.runBypassed(copy::discard);
        }
        mob.setInvisible(display.wasInvisible());
        if (display.target() != null && mob.level() instanceof ServerLevel level
                && level.getEntity(display.target()) instanceof LivingEntity target && target.isAlive()) {
            mob.setTarget(target);
        }
    }

    public static boolean isSpawning() {
        return spawning;
    }

    public static boolean isDisplay(Entity entity) {
        return originalOf(entity) != null;
    }

    public static Mob originalOf(Entity display) {
        for (Map.Entry<UUID, Display> entry : DISPLAYS.entrySet()) {
            if (entry.getValue().copy() != display) {
                continue;
            }
            if (display.level() instanceof ServerLevel level
                    && level.getEntity(entry.getKey()) instanceof Mob mob) {
                return mob;
            }
        }
        return null;
    }

    private FrozenDisplay() {
    }
}
