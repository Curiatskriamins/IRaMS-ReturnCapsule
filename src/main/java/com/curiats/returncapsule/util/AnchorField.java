package com.curiats.returncapsule.util;

import com.curiats.returncapsule.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AnchorField {
    public static final double RADIUS = 32.0D;

    public static final double HEIGHT = 8.0D;

    public static final String TAG_SLOWED = "returncapsule_anchor_slowed";

    private static final String TAG_FACTOR = "returncapsule_anchor_slow_factor";

    private static final String TAG_MOTION_X = "returncapsule_anchor_motion_x";

    private static final String TAG_MOTION_Y = "returncapsule_anchor_motion_y";

    private static final String TAG_MOTION_Z = "returncapsule_anchor_motion_z";

    private static final double SLOW_FACTOR = 0.1D;

    private static final double MIN_MOTION_SQR = 1.0E-6D;

    private static final double MAX_COMPENSATION = 100.0D;

    private static final Map<UUID, ResourceKey<Level>> SLOWED_PROJECTILES = new ConcurrentHashMap<>();

    private record AreaCache(long tick, List<AABB> areas) {
    }

    private static final Map<ResourceKey<Level>, AreaCache> AREA_CACHE = new ConcurrentHashMap<>();

    private AnchorField() {
    }

    public static boolean held(ServerPlayer player) {
        return storedAnchors(player) > 0;
    }

    public static boolean full(ServerPlayer player) {
        return countStored(player) >= AnchorStorage.CAPACITY;
    }

    public static double slowFactor(ServerPlayer player) {
        int stored = Math.min(AnchorStorage.CAPACITY, Math.max(0, countStored(player)));
        return 0.8D - stored * 0.2D;
    }

    public static int storedAnchors(ServerPlayer player) {
        int found = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (isAnchor(stack)) {
                found++;
            }
        }
        if (isAnchor(player.getOffhandItem())) {
            found++;
        }
        return found;
    }

    public static int countStored(ServerPlayer player) {
        int total = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (isAnchor(stack)) {
                total += AnchorStorage.count(stack);
            }
        }
        if (isAnchor(player.getOffhandItem())) {
            total += AnchorStorage.count(player.getOffhandItem());
        }
        return total;
    }

    private static boolean isAnchor(ItemStack stack) {
        return stack.is(ModItems.STANDARD_STORAGE_ANCHOR.get())
                && com.curiats.returncapsule.item.StandardStorageAnchorItem.guardEnabled(stack);
    }

    public static AABB heldArea(ServerPlayer holder) {
        if (holder.isSpectator() || !held(holder)) {
            return null;
        }
        return area(holder);
    }

    public static boolean heldBy(ServerPlayer holder, Vec3 position) {
        AABB area = heldArea(holder);
        return area != null && area.contains(position);
    }

    private static List<AABB> areas(ServerLevel level) {
        long now = level.getGameTime();
        AreaCache cached = AREA_CACHE.get(level.dimension());
        if (cached != null && cached.tick() == now) {
            return cached.areas();
        }
        List<AABB> areas = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && held(player)) {
                areas.add(area(player));
            }
        }
        for (com.curiats.returncapsule.entity.humanoid.NeutralHumanoid humanoid
                : level.getEntitiesOfClass(com.curiats.returncapsule.entity.humanoid.NeutralHumanoid.class,
                level.getWorldBorder().getCollisionShape().bounds())) {
            if (humanoid.isAlive()) {
                areas.add(area(humanoid));
            }
        }
        AREA_CACHE.put(level.dimension(), new AreaCache(now, areas));
        return areas;
    }

    private static boolean covers(ServerPlayer holder, Vec3 position) {
        return Math.abs(holder.getX() - position.x) < RADIUS
                && Math.abs(holder.getZ() - position.z) < RADIUS
                && Math.abs(holder.getY() - position.y) < HEIGHT;
    }

    public static boolean covers(ServerLevel level, Vec3 position) {
        for (AABB area : areas(level)) {
            if (area.contains(position)) {
                return true;
            }
        }
        return false;
    }

    public static boolean slowsProjectiles(ServerLevel level, Vec3 position) {
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && held(player) && covers(player, position)) {
                return true;
            }
        }
        return false;
    }

    private static boolean insideAny(java.util.List<ServerPlayer> anchors, Vec3 position) {
        for (ServerPlayer player : anchors) {
            if (covers(player, position)) {
                return true;
            }
        }
        return false;
    }

    public static void slow(Projectile projectile, java.util.List<ServerPlayer> anchors) {
        if (!(projectile.level() instanceof ServerLevel level)) {
            return;
        }
        Entity owner = projectile.getOwner();
        if (owner instanceof Player) {
            return;
        }
        if (!insideAny(anchors, projectile.position())) {
            restore(projectile);
            return;
        }
        double factor = 1.0D;
        for (ServerPlayer player : anchors) {
            if (covers(player, projectile.position())) {
                factor = Math.min(factor, slowFactor(player));
            }
        }
        if (factor >= 1.0D) {
            restore(projectile);
            return;
        }
        Vec3 motion = projectile.getDeltaMovement();
        if (motion.lengthSqr() < MIN_MOTION_SQR) {
            return;
        }
        CompoundTag data = projectile.getPersistentData();
        if (!data.getBoolean(TAG_SLOWED)) {
            data.putBoolean(TAG_SLOWED, true);
            data.putDouble(TAG_FACTOR, factor);
            data.putDouble(TAG_MOTION_X, motion.x);
            data.putDouble(TAG_MOTION_Y, motion.y);
            data.putDouble(TAG_MOTION_Z, motion.z);
            SLOWED_PROJECTILES.put(projectile.getUUID(), level.dimension());
        } else if (factor < data.getDouble(TAG_FACTOR)) {
            data.putDouble(TAG_FACTOR, factor);
        }
        Vec3 original = savedMotion(data);
        if (original == null) {
            return;
        }
        projectile.setDeltaMovement(original.scale(data.getDouble(TAG_FACTOR)));
    }

    public static void restore(Projectile projectile) {
        CompoundTag data = projectile.getPersistentData();
        if (!data.getBoolean(TAG_SLOWED)) {
            return;
        }
        Vec3 original = savedMotion(data);
        if (original != null) {
            projectile.setDeltaMovement(original);
        }
        clearSlowTags(data);
        SLOWED_PROJECTILES.remove(projectile.getUUID());
    }

    public static void restoreLeftovers(MinecraftServer server) {
        if (SLOWED_PROJECTILES.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, ResourceKey<Level>>> iterator = SLOWED_PROJECTILES.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, ResourceKey<Level>> entry = iterator.next();
            ServerLevel level = server.getLevel(entry.getValue());
            if (level == null) {
                iterator.remove();
                continue;
            }
            Entity entity = level.getEntity(entry.getKey());
            if (!(entity instanceof Projectile projectile) || projectile.isRemoved()) {
                iterator.remove();
                continue;
            }
            if (!slowsProjectiles(level, projectile.position())) {
                restore(projectile);
                iterator.remove();
            }
        }
    }

    public static float damageMultiplier(Entity direct, DamageSource source) {
        if (direct == null || source == null) {
            return 1.0F;
        }
        CompoundTag data = direct.getPersistentData();
        if (!data.getBoolean(TAG_SLOWED)) {
            return 1.0F;
        }
        if (source.is(DamageTypes.EXPLOSION) || source.is(DamageTypes.PLAYER_EXPLOSION)) {
            return 1.0F;
        }
        double factor = data.getDouble(TAG_FACTOR);
        if (factor <= 0.0D || factor >= 1.0D) {
            return 1.0F;
        }
        return (float) Math.min(1.0D / factor, MAX_COMPENSATION);
    }

    public static AABB area(ServerPlayer player) {
        return area((net.minecraft.world.entity.Entity) player);
    }

    public static AABB area(net.minecraft.world.entity.Entity entity) {
        return new AABB(entity.getX() - RADIUS, entity.getY() - HEIGHT, entity.getZ() - RADIUS,
                entity.getX() + RADIUS, entity.getY() + HEIGHT, entity.getZ() + RADIUS);
    }

    private static Vec3 savedMotion(CompoundTag data) {
        if (!data.contains(TAG_MOTION_X)) {
            return null;
        }
        return new Vec3(data.getDouble(TAG_MOTION_X), data.getDouble(TAG_MOTION_Y),
                data.getDouble(TAG_MOTION_Z));
    }

    private static void clearSlowTags(CompoundTag data) {
        data.remove(TAG_SLOWED);
        data.remove(TAG_FACTOR);
        data.remove(TAG_MOTION_X);
        data.remove(TAG_MOTION_Y);
        data.remove(TAG_MOTION_Z);
    }
}
