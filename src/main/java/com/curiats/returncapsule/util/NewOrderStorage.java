package com.curiats.returncapsule.util;

import com.curiats.returncapsule.Config;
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
    public static final String TAG_SPECIAL = "returncapsule_new_order_special";
    private static final String TAG_SPECIAL_ARCHIVE = "returncapsule_new_order_special_archive";
    private static final int MAX_SPECIAL_RECORDS = 128;
    private static final String TAG_TEMP = "returncapsule_new_order_temp";
    private static final String TAG_TEMP_UNTIL = "returncapsule_new_order_temp_until";
    public static final String TAG_FLOATING = "returncapsule_new_order_floating";
    private static final String TAG_TARGET = "returncapsule_new_order_target";
    public static final long TEMP_LIFETIME_TICKS = 3600L;
    public static final int FLOATING_LIFETIME_TICKS = 12000;

    private static final Map<UUID, UUID> ACTIVE = new ConcurrentHashMap<>();

    private static final Map<UUID, OwnerTarget> OWNER_TARGET = new ConcurrentHashMap<>();

    private record OwnerTarget(UUID target, long tick) {
    }

    private static final java.util.Set<String> RANDOM_EXCLUDED = java.util.Set.of(
            "minecraft:ender_dragon");

    private static final int MAX_SERIALIZED_CHARS = 65536;

    public static boolean isArchivable(LivingEntity entity) {
        if (!(entity instanceof Mob)) {
            return false;
        }
        if (matchesArchivableWhitelist(entity.getType())) {
            return true;
        }
        if (entity instanceof net.minecraft.world.entity.monster.Enemy) {
            return true;
        }
        if (entity.getType().getCategory() == net.minecraft.world.entity.MobCategory.MONSTER) {
            return true;
        }
        return entity instanceof net.minecraft.world.entity.NeutralMob;
    }

    private static boolean matchesArchivableWhitelist(net.minecraft.world.entity.EntityType<?> type) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        if (id == null) {
            return false;
        }
        try {
            for (Object raw : com.curiats.returncapsule.Config.ARCHIVABLE_WHITELIST.get()) {
                String entry = String.valueOf(raw).trim();
                if (entry.isEmpty()) {
                    continue;
                }
                if ("*".equals(entry)) {
                    return true;
                }
                if (entry.endsWith(":*")
                        && id.getNamespace().equals(entry.substring(0, entry.length() - 2))) {
                    return true;
                }
                if (entry.equals(id.toString())) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    public static ItemStack createCrystal(LivingEntity target) {
        if (target == null || !(target instanceof Mob)
                || !isArchivable(target)
                || isExcluded(target.getType())
                || com.curiats.returncapsule.guard.motion.FrozenDisplay.isDisplay(target)) {
            return ItemStack.EMPTY;
        }
        ItemStack crystal = new ItemStack(ModItems.STORAGE_CRYSTAL.get());
        CompoundTag data = crystal.getOrCreateTag();
        ResourceLocation type = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType());
        CompoundTag stored = new CompoundTag();
        if (type != null) {
            stored.putString("id", type.toString());
        }
        CompoundTag full = null;
        try {
            full = target.saveWithoutId(new CompoundTag());
        } catch (Throwable throwable) {
            com.curiats.returncapsule.ReturnCapsuleMod.LOGGER.info(
                    "[new_order] capture save threw for {}: {}", target.getType(), throwable.toString());
        }
        if (full != null) {
            if (type != null) {
                full.putString("id", type.toString());
            }
            sanitize(full);
            CompoundTag forge = full.getCompound("ForgeData");
            forge.remove(TAG_OWNER);
            forge.remove(TAG_SUMMON);
            forge.remove(com.curiats.returncapsule.guard.motion.FrozenDisplay.TAG_DISPLAY);
            full.put("ForgeData", forge);
            if (full.toString().length() <= MAX_SERIALIZED_CHARS) {
                stored = full;
            } else {
                com.curiats.returncapsule.ReturnCapsuleMod.LOGGER.info(
                        "[new_order] capture nbt too large for {} ({} chars), storing id only",
                        target.getType(), full.toString().length());
            }
        }
        data.put(TAG_ENTITY, stored);
        data.putString(TAG_NAME, target.getName().getString());
        data.putString(TAG_TYPE, type == null ? "" : type.toString());
        com.curiats.returncapsule.ReturnCapsuleMod.LOGGER.info("[new_order] capture {} detailed={}",
                target.getType(), stored.contains("Attributes") || stored.contains("HandItems"));
        return crystal;
    }

    public static void sanitize(CompoundTag tag) {
        tag.remove("UUID");
        tag.remove("Pos");
        tag.remove("Motion");
        tag.remove("Rotation");
        tag.remove("Health");
        tag.remove("DeathTime");
        tag.remove("HurtTime");
        tag.remove("HurtByTimestamp");
        tag.remove("AbsorptionAmount");
        tag.remove("FallDistance");
        tag.remove("Fire");
        tag.remove("Air");
        tag.remove("PortalCooldown");
        tag.remove("Passengers");
        tag.remove("NoAI");
        tag.remove("Invisible");
        tag.remove("ActiveEffects");
        tag.remove("Leash");
        tag.remove("HurtBy");
        tag.remove("ForgeCaps");
    }

    public static boolean hasStored(ItemStack stack) {
        return stack.is(ModItems.STORAGE_CRYSTAL.get()) && stack.hasTag()
                && stack.getTag().contains(TAG_ENTITY, CompoundTag.TAG_COMPOUND);
    }

    public static boolean canUse(ItemStack stack) {
        return stack.is(ModItems.STORAGE_CRYSTAL.get()) && stack.getDamageValue() == 0;
    }

    public static void markSpecial(Entity entity) {
        if (entity != null) {
            entity.getPersistentData().putBoolean(TAG_SPECIAL, true);
        }
    }

    public static boolean isSpecial(Entity entity) {
        return entity != null && entity.getPersistentData().getBoolean(TAG_SPECIAL);
    }

    public static void addSpecialRecord(ServerPlayer player, CompoundTag record) {
        if (player == null || record == null) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        net.minecraft.nbt.ListTag list = data.getList(TAG_SPECIAL_ARCHIVE, net.minecraft.nbt.Tag.TAG_COMPOUND);
        list.add(record.copy());
        while (list.size() > MAX_SPECIAL_RECORDS) {
            list.remove(0);
        }
        data.put(TAG_SPECIAL_ARCHIVE, list);
    }

    public static CompoundTag takeSpecialRecord(ServerPlayer player) {
        if (player == null) {
            return null;
        }
        CompoundTag data = player.getPersistentData();
        net.minecraft.nbt.ListTag list = data.getList(TAG_SPECIAL_ARCHIVE, net.minecraft.nbt.Tag.TAG_COMPOUND);
        if (list.isEmpty()) {
            return null;
        }
        CompoundTag record = list.getCompound(0).copy();
        list.remove(0);
        data.put(TAG_SPECIAL_ARCHIVE, list);
        return record;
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
                if (isSummon(entity) && !isTemporary(entity) && player.getUUID().equals(ownerOf(entity))) {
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

    public static Entity summonRecord(ServerPlayer player, CompoundTag record, Vec3 pos) {
        if (record == null || !(player.level() instanceof ServerLevel level)) {
            return null;
        }
        if (findActive(player) != null) {
            return null;
        }
        CompoundTag saved = record.getCompound("nbt").copy();
        if (!saved.contains("id") && !record.getString("type").isEmpty()) {
            saved.putString("id", record.getString("type"));
        }
        sanitize(saved);
        Entity entity = loadSaved(saved, level);
        if (!(entity instanceof Mob mob)) {
            return null;
        }
        return register(player, level, mob, pos);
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
                    || isExcluded(type)) {
                continue;
            }
            types.add(type);
        }
        for (int attempt = 0; attempt < 24 && !types.isEmpty(); attempt++) {
            net.minecraft.world.entity.EntityType<?> type = types.remove(level.random.nextInt(types.size()));
            Entity created;
            try {
                created = type.create(level);
            } catch (Throwable ignored) {
                continue;
            }
            if (!(created instanceof Mob mob)) {
                continue;
            }
            if (!isArchivable(mob)) {
                continue;
            }
            Entity summoned = register(player, level, mob, pos);
            if (summoned != null) {
                return summoned;
            }
            if (Config.ANCHOR_GUARD_DEBUG.get()) {
                com.curiats.returncapsule.ReturnCapsuleMod.LOGGER.info("[new_order] random summon failed for {}",
                        BuiltInRegistries.ENTITY_TYPE.getKey(type));
            }
            com.curiats.returncapsule.ReturnCapsuleMod.LOGGER.info("[new_order] candidate failed {} attempt={}",
                    BuiltInRegistries.ENTITY_TYPE.getKey(type), attempt);
        }
        com.curiats.returncapsule.ReturnCapsuleMod.LOGGER.info("[new_order] summonRandom gave up, pool={}",
                types.size());
        return null;
    }

    public static boolean isExcluded(net.minecraft.world.entity.EntityType<?> type) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        return id != null && RANDOM_EXCLUDED.contains(id.toString());
    }

    private static Entity register(ServerPlayer player, ServerLevel level, Mob mob, Vec3 pos) {
        mob.setUUID(UUID.randomUUID());
        mob.moveTo(pos.x, pos.y, pos.z, player.getYRot(), 0.0F);
        mob.setDeltaMovement(0.0D, 0.0D, 0.0D);
        mob.setInvisible(false);
        mob.setNoGravity(false);
        mob.setNoAi(false);
        mob.deathTime = 0;
        mob.setHealth(mob.getMaxHealth());
        mob.removeAllEffects();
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
            com.curiats.returncapsule.ReturnCapsuleMod.LOGGER.info("[new_order] register {} added={} removed={}",
                    mob.getType(), added[0], mob.isRemoved());
            return null;
        }
        ACTIVE.put(player.getUUID(), mob.getUUID());
        markSummon(level, mob);
        markOwner(player);
        return mob;
    }

    public static void markSummon(ServerLevel level, LivingEntity entity) {
        applyMark(entity);
        syncMark(level, entity);
    }

    public static void markOwner(ServerPlayer player) {
        applyMark(player);
    }

    public static void clearMark(ServerPlayer player) {
        if (player != null) {
            player.removeEffect(com.curiats.returncapsule.registry.ModEffects.ORDER_MARK.get());
        }
    }

    private static void applyMark(LivingEntity entity) {
        net.minecraft.world.effect.MobEffect effect =
                com.curiats.returncapsule.registry.ModEffects.ORDER_MARK.get();
        net.minecraft.world.effect.MobEffectInstance instance =
                new net.minecraft.world.effect.MobEffectInstance(effect, -1, 0, false, false, false);
        if (!entity.addEffect(instance)) {
            entity.forceAddEffect(new net.minecraft.world.effect.MobEffectInstance(
                    effect, -1, 0, false, false, false), null);
        }
    }

    public static void syncMark(ServerLevel level, LivingEntity entity) {
        net.minecraft.world.effect.MobEffectInstance instance =
                entity.getEffect(com.curiats.returncapsule.registry.ModEffects.ORDER_MARK.get());
        if (instance != null) {
            syncMark(level, entity, instance);
        }
    }

    public static void syncMark(ServerLevel level, LivingEntity entity,
                                net.minecraft.world.effect.MobEffectInstance instance) {
        if (instance == null) {
            return;
        }
        net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket packet =
                new net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket(
                        entity.getId(), instance);
        for (ServerPlayer viewer : level.players()) {
            viewer.connection.send(packet);
        }
    }

    private static Entity loadSaved(CompoundTag saved, ServerLevel level) {
        try {
            Entity loaded = EntityType.loadEntityRecursive(saved, level, created -> created);
            if (loaded != null) {
                return loaded;
            }
            com.curiats.returncapsule.ReturnCapsuleMod.LOGGER.info(
                    "[new_order] load returned null for {}", saved.getString("id"));
        } catch (Throwable throwable) {
            com.curiats.returncapsule.ReturnCapsuleMod.LOGGER.info(
                    "[new_order] load threw for {}: {}", saved.getString("id"), throwable.toString());
        }
        Entity fallback = createByType(saved, level);
        com.curiats.returncapsule.ReturnCapsuleMod.LOGGER.info("[new_order] fallback for {} -> {}",
                saved.getString("id"), fallback == null ? "null" : fallback.getType());
        return fallback;
    }

    private static Entity createByType(CompoundTag saved, ServerLevel level) {
        ResourceLocation id = ResourceLocation.tryParse(saved.getString("id"));
        if (id == null) {
            return null;
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);
        if (type == null) {
            return null;
        }
        try {
            return type.create(level);
        } catch (Throwable throwable) {
            com.curiats.returncapsule.ReturnCapsuleMod.LOGGER.info(
                    "[new_order] fallback create threw: {}", throwable.toString());
            return null;
        }
    }

    public static Entity summon(ServerPlayer player, ItemStack crystal, Vec3 pos) {
        boolean stored = hasStored(crystal);
        Entity active = findActive(player);
        com.curiats.returncapsule.ReturnCapsuleMod.LOGGER.info(
                "[new_order] summon stored={} serverLevel={} active={}",
                stored, player.level() instanceof ServerLevel, active != null);
        if (!stored || !(player.level() instanceof ServerLevel level)) {
            return null;
        }
        if (active != null) {
            return null;
        }
        CompoundTag data = crystal.getTag();
        CompoundTag saved = data.getCompound(TAG_ENTITY).copy();
        Entity entity = spawnFromSaved(player, level, saved, pos);
        if (entity == null) {
            return null;
        }
        ACTIVE.put(player.getUUID(), entity.getUUID());
        if (entity instanceof LivingEntity living) {
            markSummon(level, living);
        }
        markOwner(player);
        return entity;
    }

    private static Entity spawnFromSaved(ServerPlayer player, ServerLevel level, CompoundTag saved, Vec3 pos) {
        sanitize(saved);
        Entity entity = loadSaved(saved, level);
        if (entity == null) {
            return null;
        }
        entity.setUUID(UUID.randomUUID());
        entity.moveTo(pos.x, pos.y, pos.z, player.getYRot(), 0.0F);
        entity.setDeltaMovement(0.0D, 0.0D, 0.0D);
        entity.setInvisible(false);
        entity.setNoGravity(false);
        if (entity instanceof LivingEntity living) {
            living.deathTime = 0;
            living.setHealth(living.getMaxHealth());
            living.removeAllEffects();
        }
        entity.getPersistentData().putUUID(TAG_OWNER, player.getUUID());
        entity.getPersistentData().putBoolean(TAG_SUMMON, true);
        if (entity instanceof Mob mob) {
            mob.setNoAi(false);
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
            com.curiats.returncapsule.ReturnCapsuleMod.LOGGER.info(
                    "[new_order] summon add failed {} added={} removed={}",
                    entity.getType(), added[0], entity.isRemoved());
            return null;
        }
        return entity;
    }

    public static void setDesiredTarget(Mob mob, LivingEntity target) {
        if (mob == null) {
            return;
        }
        if (target == null) {
            mob.getPersistentData().remove(TAG_TARGET);
        } else {
            mob.getPersistentData().putUUID(TAG_TARGET, target.getUUID());
        }
    }

    public static LivingEntity desiredTarget(Mob mob) {
        if (mob == null || !mob.getPersistentData().hasUUID(TAG_TARGET)) {
            return null;
        }
        UUID id = mob.getPersistentData().getUUID(TAG_TARGET);
        if (id == null || !(mob.level() instanceof ServerLevel level)) {
            return null;
        }
        Entity entity = level.getEntity(id);
        return entity instanceof LivingEntity living ? living : null;
    }

    public static void adopt(ServerPlayer owner, Mob mob) {
        if (owner == null || mob == null || !(mob.level() instanceof ServerLevel level)) {
            return;
        }
        mob.getPersistentData().putUUID(TAG_OWNER, owner.getUUID());
        mob.getPersistentData().putBoolean(TAG_SUMMON, true);
        mob.getPersistentData().putBoolean(TAG_TEMP, true);
        mob.getPersistentData().putLong(TAG_TEMP_UNTIL, level.getGameTime() + TEMP_LIFETIME_TICKS);
        mob.setTarget(null);
        mob.setPersistenceRequired();
        markSummon(level, mob);
    }

    public static Entity spawnTemporary(ServerPlayer owner, ItemStack crystal, Vec3 pos) {
        if (!(owner.level() instanceof ServerLevel level) || crystal.isEmpty()) {
            return null;
        }
        CompoundTag saved = crystal.getTag().getCompound(TAG_ENTITY).copy();
        Entity entity = spawnFromSaved(owner, level, saved, pos);
        if (entity == null) {
            return null;
        }
        entity.getPersistentData().putBoolean(TAG_TEMP, true);
        entity.getPersistentData().putLong(TAG_TEMP_UNTIL, level.getGameTime() + TEMP_LIFETIME_TICKS);
        if (entity instanceof LivingEntity living) {
            markSummon(level, living);
        }
        return entity;
    }

    public static boolean isTemporary(Entity entity) {
        return entity != null && entity.getPersistentData().getBoolean(TAG_TEMP);
    }

    public static long tempUntil(Entity entity) {
        return entity == null ? 0L : entity.getPersistentData().getLong(TAG_TEMP_UNTIL);
    }

    public static net.minecraft.nbt.CompoundTag takeRandomRecord(ServerPlayer player) {
        net.minecraft.world.item.ItemStack core =
                com.curiats.returncapsule.util.PolycrystallineMatrixCore.findActiveStack(player);
        CompoundTag data = core.isEmpty() ? player.getPersistentData() : core.getOrCreateTag();
        net.minecraft.nbt.ListTag list = data.getList(
                com.curiats.returncapsule.event.PolycrystallineMatrixCoreEvents.TAG_RECORDS,
                net.minecraft.nbt.Tag.TAG_COMPOUND);
        if (list.isEmpty()) {
            return null;
        }
        return list.getCompound(player.getRandom().nextInt(list.size())).copy();
    }

    public static void removeRecord(ServerPlayer player, CompoundTag record) {
        if (record == null) {
            return;
        }
        net.minecraft.world.item.ItemStack core =
                com.curiats.returncapsule.util.PolycrystallineMatrixCore.findActiveStack(player);
        CompoundTag data = core.isEmpty() ? player.getPersistentData() : core.getOrCreateTag();
        net.minecraft.nbt.ListTag list = data.getList(
                com.curiats.returncapsule.event.PolycrystallineMatrixCoreEvents.TAG_RECORDS,
                net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int index = 0; index < list.size(); index++) {
            if (list.getCompound(index).equals(record)) {
                list.remove(index);
                data.put(com.curiats.returncapsule.event.PolycrystallineMatrixCoreEvents.TAG_RECORDS, list);
                if (!core.isEmpty()) {
                    player.getInventory().setChanged();
                }
                return;
            }
        }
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
