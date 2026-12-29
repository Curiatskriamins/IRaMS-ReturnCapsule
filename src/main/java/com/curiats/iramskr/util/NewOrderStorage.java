package com.curiats.iramskr.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.curiats.iramskr.Config;
import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.guard.conversion.ConversionGuard;
import com.curiats.iramskr.registry.ModEffects;
import com.curiats.iramskr.registry.ModItems;
import com.curiats.iramskr.entity.humanoid.NeutralHumanoid;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class NewOrderStorage {

    public static final String TAG_ENTITY = "iramskr_new_order_entity";
    public static final String TAG_ENTITY_NAME = "entityname";
    public static final String TAG_OWNER = "iramskr_new_order_owner";
    public static final String TAG_SUMMON = "iramskr_new_order_summon";
    public static final String TAG_NAME = "iramskr_new_order_name";
    public static final String TAG_TYPE = "iramskr_new_order_type";
    private static final String TAG_ARCHIVE_RECORDS = "iramskr_new_order_records";
    public static final int MAX_ARCHIVE_RECORDS = 5;
    private static final String TAG_TEMP = "iramskr_new_order_temp";
    private static final String TAG_TEMP_UNTIL = "iramskr_new_order_temp_until";
    public static final String TAG_FLOATING = "iramskr_new_order_floating";
    private static final String TAG_TARGET = "iramskr_new_order_target";
    public static final long TEMP_LIFETIME_TICKS = 3600L;
    public static final int FLOATING_LIFETIME_TICKS = 12000;

    private static final Map<UUID, UUID> ACTIVE = new ConcurrentHashMap<>();

    private static final Map<UUID, OwnerTarget> OWNER_TARGET = new ConcurrentHashMap<>();

    private record OwnerTarget(UUID target, long tick) {
    }

    private static final Set<String> RANDOM_EXCLUDED = Set.of(
            "minecraft:ender_dragon");

    private static final int MAX_SERIALIZED_CHARS = 65536;

    public static boolean isArchivable(LivingEntity entity) {
        if (!(entity instanceof Mob mob) || !isUsefulArchivedMob(mob)) {
            return false;
        }
        if (entity instanceof NeutralHumanoid) {
            return false;
        }
        if (matchesArchivableWhitelist(entity.getType())) {
            return true;
        }
        if (entity instanceof Enemy) {
            return true;
        }
        if (entity.getType().getCategory() == MobCategory.MONSTER) {
            return true;
        }
        return entity instanceof NeutralMob;
    }

    /**
     * An archived mob is meant to be released again and to fight for its owner, so
     * creatures that cannot move or have no way to deal damage are rejected: they
     * would only waste an archive slot and a summon.
     */
    public static boolean isUsefulArchivedMob(Mob mob) {
        return canMove(mob) && canFight(mob);
    }

    private static boolean canMove(Mob mob) {
        if (mob.isNoAi()) {
            return false;
        }
        AttributeInstance speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed != null && speed.getValue() > 0.0D;
    }

    private static boolean canFight(Mob mob) {
        if (mob instanceof RangedAttackMob) {
            return true;
        }
        AttributeInstance damage = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damage != null && damage.getValue() > 0.0D) {
            return true;
        }
        if (mob instanceof Enemy || mob instanceof NeutralMob) {
            return true;
        }
        return mob.getType().getCategory() == MobCategory.MONSTER;
    }

    private static boolean matchesArchivableWhitelist(EntityType<?> type) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        if (id == null) {
            return false;
        }
        try {
            for (Object raw : Config.ARCHIVABLE_WHITELIST.get()) {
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
            || isExcluded(target.getType())) {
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
            IramskrMod.LOGGER.warn(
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
            full.put("ForgeData", forge);
            if (full.toString().length() <= MAX_SERIALIZED_CHARS) {
                stored = full;
            } else {
                IramskrMod.LOGGER.warn(
                        "[new_order] capture nbt too large for {} ({} chars), storing id only",
                        target.getType(), full.toString().length());
            }
        }
        data.put(TAG_ENTITY, stored);
        data.putString(TAG_NAME, target.getName().getString());
        data.putString(TAG_TYPE, type == null ? "" : type.toString());
        crystal.setDamageValue(crystal.getMaxDamage());
        return crystal;
    }

    public static int archiveCount(ItemStack holder) {
        if (holder == null || !holder.hasTag()) {
            return 0;
        }
        return holder.getTag().getList(TAG_ARCHIVE_RECORDS, Tag.TAG_COMPOUND).size();
    }

    public static Component archiveDisplayNames(ItemStack holder) {
        if (holder == null || !holder.hasTag()) {
            return Component.empty();
        }
        ListTag list = holder.getTag().getList(TAG_ARCHIVE_RECORDS, Tag.TAG_COMPOUND);
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            Component name = recordDisplayName(list.getCompound(i));
            if (name == null) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(", ");
            }
            builder.append(name.getString());
        }
        return Component.literal(builder.toString());
    }

    public static boolean recordKill(ServerPlayer player, LivingEntity victim) {
        if (player == null || victim == null || player.level().isClientSide
                || victim.level().isClientSide || victim instanceof Player) {
            return false;
        }
        ItemStack holder = player.getOffhandItem();
        if (!holder.is(ModItems.NEW_ORDER.get())) {
            return false;
        }
        if (!(victim instanceof Mob) || !isArchivable(victim) || isExcluded(victim.getType())) {
            return false;
        }
        ResourceLocation type = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType());
        if (type == null) {
            return false;
        }
        CompoundTag record = new CompoundTag();
        record.putString("type", type.toString());
        CompoundTag saved = victim.saveWithoutId(new CompoundTag());
        saved.putString("id", type.toString());
        sanitize(saved);
        stripVolatileForgeData(saved);
        record.put("nbt", saved);
        if (record.toString().length() > MAX_SERIALIZED_CHARS) {
            return false;
        }
        return addArchiveRecord(holder, record);
    }

    private static void stripVolatileForgeData(CompoundTag saved) {
        if (!saved.contains("ForgeData", Tag.TAG_COMPOUND)) {
            return;
        }
        CompoundTag forge = saved.getCompound("ForgeData").copy();
        forge.remove(TAG_OWNER);
        forge.remove(TAG_SUMMON);
        forge.remove(TAG_TEMP);
        forge.remove(TAG_TEMP_UNTIL);
        forge.remove(TAG_FLOATING);
        forge.remove(TAG_TARGET);
        forge.remove("iramskr_malicious_attacker");
        if (forge.isEmpty()) {
            saved.remove("ForgeData");
        } else {
            saved.put("ForgeData", forge);
        }
    }

    public static boolean addArchiveRecord(ItemStack holder, CompoundTag record) {
        if (holder == null || holder.isEmpty() || record == null) {
            return false;
        }
        CompoundTag wrapped = wrapRecord(record);
        if (wrapped == null) {
            return false;
        }
        CompoundTag data = holder.getOrCreateTag();
        ListTag list = data.getList(TAG_ARCHIVE_RECORDS, Tag.TAG_COMPOUND);
        CompoundTag entry = wrapped.getCompound("nbt");
        for (int i = 0; i < list.size(); i++) {
            if (list.getCompound(i).getCompound("nbt").equals(entry)) {
                return false;
            }
        }
        list.add(wrapped);
        int total = 0;
        for (int i = 0; i < list.size(); i++) {
            total += list.getCompound(i).toString().length();
        }
        while (list.size() > MAX_ARCHIVE_RECORDS) {
            total -= list.getCompound(0).toString().length();
            list.remove(0);
        }
        while (total > MAX_SERIALIZED_CHARS && list.size() > 1) {
            total -= list.getCompound(0).toString().length();
            list.remove(0);
        }
        if (total > MAX_SERIALIZED_CHARS) {
            list.remove(list.size() - 1);
        }
        data.put(TAG_ARCHIVE_RECORDS, list);
        return true;
    }

    public static CompoundTag randomArchiveRecord(ItemStack holder) {
        if (holder == null || !holder.hasTag()) {
            return null;
        }
        ListTag list = holder.getTag().getList(TAG_ARCHIVE_RECORDS, Tag.TAG_COMPOUND);
        if (list.isEmpty()) {
            return null;
        }
        return list.getCompound(java.util.concurrent.ThreadLocalRandom.current().nextInt(list.size())).copy();
    }

    public static CompoundTag takeLastArchiveRecord(ItemStack holder) {
        if (holder == null || !holder.hasTag()) {
            return null;
        }
        CompoundTag data = holder.getTag();
        ListTag list = data.getList(TAG_ARCHIVE_RECORDS, Tag.TAG_COMPOUND);
        if (list.isEmpty()) {
            return null;
        }
        CompoundTag record = list.getCompound(list.size() - 1).copy();
        list.remove(list.size() - 1);
        data.put(TAG_ARCHIVE_RECORDS, list);
        return record;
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
        if (!hasStoredData(stack)) {
            return false;
        }
        return hasResolvableType(entityNbt(stack.getTag().getCompound(TAG_ENTITY)));
    }

    private static boolean hasResolvableType(CompoundTag entity) {
        if (entity == null || entity.isEmpty()) {
            return false;
        }
        ResourceLocation id = ResourceLocation.tryParse(entity.getString("id"));
        return id != null && BuiltInRegistries.ENTITY_TYPE.containsKey(id);
    }

    public static boolean hasStoredData(ItemStack stack) {
        return stack.is(ModItems.STORAGE_CRYSTAL.get()) && stack.hasTag()
                && stack.getTag().contains(TAG_ENTITY, CompoundTag.TAG_COMPOUND);
    }

    public static boolean hasEntityNameTag(ItemStack stack) {
        return stack.is(ModItems.STORAGE_CRYSTAL.get()) && stack.hasTag()
                && stack.getTag().contains(TAG_ENTITY_NAME, Tag.TAG_STRING);
    }

    public static boolean normalizeEntityName(ItemStack stack) {
        if (!hasEntityNameTag(stack)) {
            return false;
        }
        if (hasStoredData(stack)) {
            return hasStored(stack);
        }
        CompoundTag data = stack.getTag();
        ResourceLocation id = ResourceLocation.tryParse(data.getString(TAG_ENTITY_NAME).trim());
        if (id == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
            return false;
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);
        if (type == null) {
            return false;
        }
        CompoundTag stored = new CompoundTag();
        stored.putString("id", id.toString());
        data.put(TAG_ENTITY, stored);
        data.putString(TAG_TYPE, id.toString());
        if (data.getString(TAG_NAME).isEmpty()) {
            data.putString(TAG_NAME, type.getDescription().getString());
        }
        data.remove(TAG_ENTITY_NAME);
        return true;
    }

    private static CompoundTag entityNbt(CompoundTag holder) {
        if (holder == null || holder.isEmpty()) {
            return new CompoundTag();
        }
        if (holder.contains(TAG_ENTITY, CompoundTag.TAG_COMPOUND)) {
            return entityNbt(holder.getCompound(TAG_ENTITY));
        }
        if (holder.contains("nbt", CompoundTag.TAG_COMPOUND)) {
            return holder.getCompound("nbt").copy();
        }
        return holder.copy();
    }

    private static CompoundTag wrapRecord(CompoundTag record) {
        CompoundTag entity = entityNbt(record);
        if (entity.isEmpty()) {
            return null;
        }
        String type = record.getString("type");
        if (type.isEmpty()) {
            type = entity.getString("id");
        }
        if (type.isEmpty()) {
            return null;
        }
        entity.putString("id", type);
        CompoundTag wrapped = new CompoundTag();
        wrapped.putString("type", type);
        wrapped.put("nbt", entity);
        return wrapped;
    }

    private static String displayName(String typeId) {
        if (typeId == null || typeId.isEmpty()) {
            return "";
        }
        ResourceLocation id = ResourceLocation.tryParse(typeId);
        if (id == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
            return typeId;
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);
        return type == null ? typeId : type.getDescription().getString();
    }

    public static Component storedDisplayName(ItemStack stack) {
        if (!hasStoredData(stack)) {
            if (hasEntityNameTag(stack)) {
                ResourceLocation id = ResourceLocation.tryParse(
                        stack.getTag().getString(TAG_ENTITY_NAME).trim());
                EntityType<?> type = id != null && BuiltInRegistries.ENTITY_TYPE.containsKey(id)
                        ? BuiltInRegistries.ENTITY_TYPE.get(id) : null;
                if (type != null) {
                    return type.getDescription();
                }
            }
            return null;
        }
        CompoundTag entity = entityNbt(stack.getTag().getCompound(TAG_ENTITY));
        return describe(entity, stack.getTag().getString(TAG_NAME));
    }

    public static Component recordDisplayName(CompoundTag record) {
        if (record == null || record.isEmpty()) {
            return null;
        }
        CompoundTag entity = entityNbt(record);
        return describe(entity, record.getString(TAG_NAME));
    }

    private static Component describe(CompoundTag entity, String fallback) {
        String custom = entity.getString("CustomName");
        if (!custom.isEmpty()) {
            return Component.literal(custom);
        }
        ResourceLocation id = ResourceLocation.tryParse(entity.getString("id"));
        EntityType<?> type = id != null && BuiltInRegistries.ENTITY_TYPE.containsKey(id)
                ? BuiltInRegistries.ENTITY_TYPE.get(id) : null;
        if (type != null) {
            Component description = type.getDescription();
            if (!isKey(description.getString(), description)) {
                return description;
            }
        }
        String stored = fallback == null ? "" : fallback.trim();
        if (!stored.isEmpty() && !looksLikeKey(stored)) {
            return Component.literal(stored);
        }
        if (id != null) {
            return Component.literal(humanize(id.getPath()));
        }
        return stored.isEmpty() ? null : Component.literal(stored);
    }

    private static boolean isKey(String text, Component source) {
        if (source.getContents() instanceof TranslatableContents translatable
                && translatable.getKey().equals(text)) {
            return true;
        }
        return looksLikeKey(text);
    }

    private static boolean looksLikeKey(String text) {
        return text.indexOf('.') >= 0 && text.indexOf(' ') < 0;
    }

    private static String humanize(String path) {
        String[] parts = path.split("_");
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return builder.toString();
    }

    public static boolean canUse(ItemStack stack) {
        return stack.is(ModItems.STORAGE_CRYSTAL.get()) && stack.getDamageValue() == 0;
    }

    public static ItemStack crystalFromRecord(CompoundTag record) {
        if (record == null || record.isEmpty()) {
            return ItemStack.EMPTY;
        }
        CompoundTag entity = entityNbt(record);
        if (entity.isEmpty()) {
            return ItemStack.EMPTY;
        }
        String type = record.getString("type");
        if (!entity.contains("id") && !type.isEmpty()) {
            entity.putString("id", type);
        }
        String id = entity.getString("id");
        if (id.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack crystal =
                new ItemStack(ModItems.STORAGE_CRYSTAL.get());
        CompoundTag tag = crystal.getOrCreateTag();
        tag.put(TAG_ENTITY, entity);
        tag.putString(TAG_TYPE, id);
        tag.putString(TAG_NAME, "");
        return crystal;
    }

    public static String storedName(ItemStack stack) {
        if (!hasStoredData(stack)) {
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
                if (!entity.isAlive() || entity.isRemoved()) {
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
        CompoundTag saved = entityNbt(record);
        if (!saved.contains("id") && !record.getString("type").isEmpty()) {
            saved.putString("id", record.getString("type"));
        }
        if (saved.getString("id").isEmpty()) {
            return null;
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
        List<EntityType<?>> types = new ArrayList<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (type == null || type == EntityType.PLAYER
                    || type.getCategory() == MobCategory.MISC
                    || isExcluded(type)) {
                continue;
            }
            types.add(type);
        }
        for (int attempt = 0; attempt < 24 && !types.isEmpty(); attempt++) {
            EntityType<?> type = types.remove(level.random.nextInt(types.size()));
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
        }
        IramskrMod.LOGGER.warn("[new_order] summonRandom gave up, pool={}",
                types.size());
        return null;
    }

    public static boolean isExcluded(EntityType<?> type) {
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
            IramskrMod.LOGGER.warn("[new_order] register {} added={} removed={}",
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

    public static void markLinkedVisual(ServerLevel level, LivingEntity entity) {
        MobEffectInstance instance = new MobEffectInstance(
                ModEffects.ORDER_MARK_VISUAL.get(), -1, 0, false, false, false);
        ClientboundUpdateMobEffectPacket packet =
                new ClientboundUpdateMobEffectPacket(entity.getId(), instance);
        for (ServerPlayer viewer : level.players()) {
            viewer.connection.send(packet);
        }
    }

    public static void clearLinkedVisual(ServerLevel level, LivingEntity entity) {
        ClientboundRemoveMobEffectPacket packet = new ClientboundRemoveMobEffectPacket(
                entity.getId(), ModEffects.ORDER_MARK_VISUAL.get());
        for (ServerPlayer viewer : level.players()) {
            viewer.connection.send(packet);
        }
    }

    public static void markOwner(ServerPlayer player) {
        applyMark(player);
    }

    public static void clearMark(ServerPlayer player) {
        if (player != null) {
            player.removeEffect(ModEffects.ORDER_MARK.get());
        }
    }

    private static void applyMark(LivingEntity entity) {
        MobEffect effect =
                ModEffects.ORDER_MARK.get();
        MobEffectInstance instance =
                new MobEffectInstance(effect, -1, 0, false, false, false);
        if (!entity.addEffect(instance)) {
            entity.forceAddEffect(new MobEffectInstance(
                    effect, -1, 0, false, false, false), null);
        }
    }

    public static void syncMark(ServerLevel level, LivingEntity entity) {
        MobEffectInstance instance =
                entity.getEffect(ModEffects.ORDER_MARK.get());
        if (instance != null) {
            syncMark(level, entity, instance);
        }
    }

    public static void syncMark(ServerLevel level, LivingEntity entity,
                                MobEffectInstance instance) {
        if (instance == null) {
            return;
        }
        ClientboundUpdateMobEffectPacket packet =
                new ClientboundUpdateMobEffectPacket(
                        entity.getId(), instance);
        for (ServerPlayer viewer : level.players()) {
            viewer.connection.send(packet);
        }
    }

    private static Entity loadSaved(CompoundTag saved, ServerLevel level) {
        if (!hasResolvableType(saved)) {
            return null;
        }
        try {
            Entity loaded = EntityType.loadEntityRecursive(saved, level, created -> created);
            if (loaded != null) {
                return loaded;
            }
            IramskrMod.LOGGER.warn(
                    "[new_order] load returned null for {}", saved.getString("id"));
        } catch (Throwable throwable) {
            IramskrMod.LOGGER.warn(
                    "[new_order] load threw for {}: {}", saved.getString("id"), throwable.toString());
        }
        return createByType(saved, level);
    }

    private static Entity createByType(CompoundTag saved, ServerLevel level) {
        ResourceLocation id = ResourceLocation.tryParse(saved.getString("id"));
        if (id == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
            return null;
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);
        if (type == null) {
            return null;
        }
        try {
            return type.create(level);
        } catch (Throwable throwable) {
            IramskrMod.LOGGER.warn(
                    "[new_order] fallback create threw: {}", throwable.toString());
            return null;
        }
    }

    public static Entity summon(ServerPlayer player, ItemStack crystal, Vec3 pos) {
        boolean stored = hasStored(crystal);
        Entity active = findActive(player);
        if (!stored || !(player.level() instanceof ServerLevel level)) {
            return null;
        }
        if (active != null) {
            return null;
        }
        CompoundTag data = crystal.getTag();
        CompoundTag saved = entityNbt(data.getCompound(TAG_ENTITY));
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
            IramskrMod.LOGGER.warn(
                    "[new_order] summon add failed {} added={} removed={}",
                    entity.getType(), added[0], entity.isRemoved());
            return null;
        }
        return entity;
    }

    public static void clearTarget(Mob mob) {
        if (mob == null) {
            return;
        }
        mob.setTarget(null);
        try {
            Brain<?> brain = mob.getBrain();
            if (brain != null) {
                brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
            }
        } catch (Throwable ignored) {
        }
    }

    public static void guardBrainTarget(Mob mob) {
        if (mob == null) {
            return;
        }
        try {
            Brain<?> brain = mob.getBrain();
            if (brain == null) {
                return;
            }
            LivingEntity target = brain.getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
            if (target == null) {
                return;
            }
            if (target instanceof Player || isSummon(target) || Pets.isPet(target)) {
                brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
                mob.setTarget(null);
            }
        } catch (Throwable ignored) {
        }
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
        CompoundTag saved = entityNbt(crystal.getTag().getCompound(TAG_ENTITY));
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
