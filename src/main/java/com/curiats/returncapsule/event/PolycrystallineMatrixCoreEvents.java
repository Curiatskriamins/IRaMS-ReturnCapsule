package com.curiats.returncapsule.event;

import java.util.UUID;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.util.NewOrderStorage;
import com.curiats.returncapsule.util.PolycrystallineMatrixCore;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PolycrystallineMatrixCoreEvents {
    public static final String TAG_RECORDS = "returncapsule:polycrystalline_matrix_core_records";

    private static final int MAX_RECORDS = 128;

    private static final int MAX_SERIALIZED_CHARS = 65536;

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PolycrystallineMatrixCore.clear(player);
            return;
        }
        if (event.isCanceled() || event.getEntity().level().isClientSide) {
            return;
        }
        ServerPlayer player = creditedPlayer(event);
        if (player == null || !PolycrystallineMatrixCore.isActive(player)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        ResourceLocation type = BuiltInRegistries.ENTITY_TYPE
                .getKey(victim.getType());
        if (type == null) {
            return;
        }
        if (NewOrderStorage.isExcluded(victim.getType())) {
            return;
        }
        if (!(victim instanceof net.minecraft.world.entity.Mob mob)
                || !NewOrderStorage.isArchivable(victim)) {
            return;
        }
        try {
            CompoundTag record = new CompoundTag();
            record.putString("type", type.toString());
            CompoundTag saved = victim.saveWithoutId(new CompoundTag());
            saved.putString("id", type.toString());
            NewOrderStorage.sanitize(saved);
            record.put("nbt", saved);
            int recordChars = record.toString().length();
            if (recordChars > MAX_SERIALIZED_CHARS) {
                return;
            }

            ItemStack core = PolycrystallineMatrixCore.findActiveStack(player);
            if (!core.isEmpty()) {
                CompoundTag itemTag = core.getOrCreateTag();
                append(itemTag, record, recordChars);
                player.getInventory().setChanged();
                return;
            }

            append(player.getPersistentData(), record, recordChars);
        } catch (Throwable throwable) {
            ReturnCapsuleMod.LOGGER.warn("[polycrystal] failed to record kill of {}: {}",
                    type, throwable.toString());
        }
    }

    private static ServerPlayer creditedPlayer(LivingDeathEvent event) {
        Entity source = event.getSource().getEntity();
        if (source instanceof ServerPlayer player) {
            return player;
        }
        if (source == null || !NewOrderStorage.isSummon(source)) {
            return null;
        }
        UUID owner = NewOrderStorage.ownerOf(source);
        if (owner == null || !(source.level() instanceof ServerLevel level)) {
            return null;
        }
        return level.getServer() == null ? null
                : level.getServer().getPlayerList().getPlayer(owner);
    }

    public static CompoundTag takeRandomRecord(ServerPlayer player) {
        ItemStack core =
                PolycrystallineMatrixCore.findActiveStack(player);
        CompoundTag data = core.isEmpty() ? player.getPersistentData() : core.getOrCreateTag();
        ListTag list = data.getList(TAG_RECORDS, Tag.TAG_COMPOUND);
        if (list.isEmpty()) {
            return null;
        }
        int index = player.getRandom().nextInt(list.size());
        CompoundTag record = list.getCompound(index).copy();
        list.remove(index);
        data.put(TAG_RECORDS, list);
        if (!core.isEmpty()) {
            player.getInventory().setChanged();
        }
        return record;
    }

    private static void append(CompoundTag data, CompoundTag record, int recordChars) {
        ListTag list = data.getList(TAG_RECORDS, Tag.TAG_COMPOUND);
        list.add(record);
        int totalChars = recordChars;
        for (int i = 0; i < list.size() - 1; i++) {
            totalChars += list.getCompound(i).toString().length();
        }
        while (list.size() > MAX_RECORDS || totalChars > MAX_SERIALIZED_CHARS) {
            totalChars -= list.getCompound(0).toString().length();
            list.remove(0);
        }
        data.put(TAG_RECORDS, list);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PolycrystallineMatrixCore.clear(event.getEntity());
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        PolycrystallineMatrixCore.clear(event.getEntity());
        PolycrystallineMatrixCore.clear(event.getOriginal());
    }

    private PolycrystallineMatrixCoreEvents() {
    }
}
