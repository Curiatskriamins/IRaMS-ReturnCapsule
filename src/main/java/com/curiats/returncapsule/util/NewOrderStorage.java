package com.curiats.returncapsule.util;

import com.curiats.returncapsule.guard.conversion.ConversionGuard;
import com.curiats.returncapsule.registry.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class NewOrderStorage {

    public static final String TAG_ENTITY = "returncapsule_new_order_entity";
    public static final String TAG_OWNER = "returncapsule_new_order_owner";
    public static final String TAG_SUMMON = "returncapsule_new_order_summon";
    public static final String TAG_NAME = "returncapsule_new_order_name";
    public static final String TAG_TYPE = "returncapsule_new_order_type";

    private static final Map<UUID, UUID> ACTIVE = new ConcurrentHashMap<>();

    private static final Map<UUID, OwnerTarget> OWNER_TARGET = new ConcurrentHashMap<>();

    private record OwnerTarget(UUID target, long tick) {
    }

    public static ItemStack createCrystal(LivingEntity target) {
        if (target == null || com.curiats.returncapsule.guard.motion.FrozenDisplay.isDisplay(target)) {
            return ItemStack.EMPTY;
        }
        ItemStack crystal = new ItemStack(ModItems.STORAGE_CRYSTAL.get());
        CompoundTag data = crystal.getOrCreateTag();
        CompoundTag entity;
        try {
            entity = target.saveWithoutId(new CompoundTag());
        } catch (Throwable throwable) {
            return ItemStack.EMPTY;
        }
        entity.remove("UUID");
        entity.remove("Passengers");
        entity.remove("NoAI");
        entity.remove("ActiveEffects");
        CompoundTag forge = entity.getCompound("ForgeData");
        forge.remove(TAG_OWNER);
        forge.remove(TAG_SUMMON);
        forge.remove(com.curiats.returncapsule.guard.motion.FrozenDisplay.TAG_DISPLAY);
        entity.put("ForgeData", forge);
        if (entity.toString().length() > 65536) {
            return ItemStack.EMPTY;
        }
        data.put(TAG_ENTITY, entity);
        data.putString(TAG_NAME, target.getName().getString());
        ResourceLocation type = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType());
        data.putString(TAG_TYPE, type == null ? "" : type.toString());
        return crystal;
    }

    public static boolean hasStored(ItemStack stack) {
        return stack.is(ModItems.STORAGE_CRYSTAL.get()) && stack.hasTag()
                && stack.getTag().contains(TAG_ENTITY, CompoundTag.TAG_COMPOUND);
    }

    public static String storedName(ItemStack stack) {
        if (!hasStored(stack)) {
            return "";
        }
        return stack.getTag().getString(TAG_NAME);
    }

    public static ItemStack randomCrystal(Player player) {
        List<ItemStack> crystals = new ArrayList<>();
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(ModItems.STORAGE_CRYSTAL.get())) {
                crystals.add(stack);
            }
        }
        if (player.getOffhandItem().is(ModItems.STORAGE_CRYSTAL.get())) {
            crystals.add(player.getOffhandItem());
        }
        if (crystals.isEmpty()) {
            return ItemStack.EMPTY;
        }
        return crystals.get(player.getRandom().nextInt(crystals.size()));
    }

    public static void markOwnerTarget(Entity player, Entity target) {
        if (player != null && target != null) {
            OWNER_TARGET.put(player.getUUID(), new OwnerTarget(target.getUUID(),
                    player.level().getGameTime()));
        }
    }

    public static boolean isOwnerTarget(Entity player, Entity target) {
        if (player == null || target == null) {
            return false;
        }
        OwnerTarget stored = OWNER_TARGET.get(player.getUUID());
        if (stored == null) {
            return false;
        }
        if (player.level().getGameTime() - stored.tick() > 200L) {
            OWNER_TARGET.remove(player.getUUID());
            return false;
        }
        return target.getUUID().equals(stored.target());
    }

    public static void clearOwnerTarget(Player player) {
        if (player != null) {
            OWNER_TARGET.remove(player.getUUID());
        }
    }

    public static Entity findActive(Player player) {
        if (!(player instanceof ServerPlayer server) || server.getServer() == null) {
            return null;
        }
        for (ServerLevel level : server.getServer().getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (!entity.isAlive() || entity.isRemoved()
                        || com.curiats.returncapsule.guard.motion.FrozenDisplay.isDisplay(entity)) {
                    continue;
                }
                if (isSummon(entity) && player.getUUID().equals(ownerOf(entity))) {
                    return entity;
                }
            }
        }
        return null;
    }

    public static UUID active(Player player) {
        return player == null ? null : ACTIVE.get(player.getUUID());
    }

    public static void clearActive(Player player, UUID entity) {
        if (player == null || entity == null) {
            return;
        }
        ACTIVE.computeIfPresent(player.getUUID(), (key, value) -> value.equals(entity) ? null : value);
    }

    public static void clearActive(Player player) {
        ACTIVE.remove(player.getUUID());
    }

    public static Entity summonRandom(ServerPlayer player, Vec3 pos) {
        if (!(player.level() instanceof ServerLevel level)) {
            return null;
        }
        Entity current = findActive(player);
        if (current != null) {
            return null;
        }
        List<net.minecraft.world.entity.EntityType<?>> types = new ArrayList<>();
        for (net.minecraft.world.entity.EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (type == null || type == EntityType.PLAYER
                    || type.getCategory() == net.minecraft.world.entity.MobCategory.MISC
                    || !type.canSummon()) {
                continue;
            }
            types.add(type);
        }
        for (int attempt = 0; attempt < 24 && !types.isEmpty(); attempt++) {
            net.minecraft.world.entity.EntityType<?> type = types.get(level.random.nextInt(types.size()));
            Entity created;
            try {
                created = type.create(level);
            } catch (Throwable ignored) {
                types.remove(type);
                continue;
            }
            if (!(created instanceof Mob mob)) {
                types.remove(type);
                continue;
            }
            return register(player, level, mob, pos);
        }
        return null;
    }

    private static Entity register(ServerPlayer player, ServerLevel level, Mob mob, Vec3 pos) {
        mob.setUUID(UUID.randomUUID());
        mob.moveTo(pos.x, pos.y, pos.z, player.getYRot(), 0.0F);
        mob.getPersistentData().putUUID(TAG_OWNER, player.getUUID());
        mob.getPersistentData().putBoolean(TAG_SUMMON, true);
        mob.setPersistenceRequired();
        mob.setTarget(null);
        boolean[] added = {false};
        try {
            ConversionGuard.runBypassed(() -> added[0] = level.addFreshEntity(mob));
        } catch (Throwable throwable) {
            added[0] = false;
        }
        if (!added[0] || mob.isRemoved()) {
            return null;
        }
        ACTIVE.put(player.getUUID(), mob.getUUID());
        return mob;
    }

    public static Entity summon(ServerPlayer player, ItemStack crystal, Vec3 pos) {
        if (!hasStored(crystal) || !(player.level() instanceof ServerLevel level)) {
            return null;
        }
        Entity current = findActive(player);
        if (current != null) {
            return null;
        }
        CompoundTag data = crystal.getTag();
        CompoundTag saved = data.getCompound(TAG_ENTITY).copy();
        Entity entity;
        try {
            entity = EntityType.loadEntityRecursive(saved, level, created -> created);
        } catch (Throwable throwable) {
            return null;
        }
        if (entity == null) {
            return null;
        }
        entity.setUUID(UUID.randomUUID());
        entity.moveTo(pos.x, pos.y, pos.z, player.getYRot(), 0.0F);
        entity.getPersistentData().putUUID(TAG_OWNER, player.getUUID());
        entity.getPersistentData().putBoolean(TAG_SUMMON, true);
        if (entity instanceof Mob mob) {
            mob.setPersistenceRequired();
            mob.setTarget(null);
        }
        final Entity summoned = entity;
        boolean[] added = {false};
        try {
            ConversionGuard.runBypassed(() -> added[0] = level.addFreshEntity(summoned));
        } catch (Throwable throwable) {
            added[0] = false;
        }
        if (!added[0] || entity.isRemoved()) {
            return null;
        }
        ACTIVE.put(player.getUUID(), entity.getUUID());
        return entity;
    }

    public static void forget(UUID player) {
        ACTIVE.remove(player);
    }

    public static UUID ownerOf(Entity entity) {
        if (entity == null || !entity.getPersistentData().contains(TAG_OWNER)) {
            return null;
        }
        return entity.getPersistentData().getUUID(TAG_OWNER);
    }

    public static boolean isSummon(Entity entity) {
        return entity != null && entity.getPersistentData().getBoolean(TAG_SUMMON)
                && ownerOf(entity) != null;
    }

    private NewOrderStorage() {
    }
}
