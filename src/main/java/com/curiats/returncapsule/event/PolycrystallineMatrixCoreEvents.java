package com.curiats.returncapsule.event;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.util.PolycrystallineMatrixCore;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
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
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)
                || !PolycrystallineMatrixCore.isActive(player)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        net.minecraft.resources.ResourceLocation type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                .getKey(victim.getType());
        if (type == null) {
            return;
        }
        try {
            CompoundTag record = new CompoundTag();
            record.putString("type", type.toString());
            record.put("nbt", victim.saveWithoutId(new CompoundTag()));
            int recordChars = record.toString().length();
            if (recordChars > MAX_SERIALIZED_CHARS) {
                return;
            }

            net.minecraft.world.item.ItemStack core = PolycrystallineMatrixCore.findActiveStack(player);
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
    public static void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        PolycrystallineMatrixCore.clear(event.getEntity());
    }

    @SubscribeEvent
    public static void onClone(net.minecraftforge.event.entity.player.PlayerEvent.Clone event) {
        PolycrystallineMatrixCore.clear(event.getEntity());
        PolycrystallineMatrixCore.clear(event.getOriginal());
    }

    private PolycrystallineMatrixCoreEvents() {
    }
}
