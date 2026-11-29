package com.curiats.returncapsule.event;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The standard storage anchor is not owned by anyone, but it is never destroyed and never drops on death: mobs cannot
 * pick it up and destroyed item entities hand it back to a nearby player.
 */
@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AnchorProtectionEvents {

    private static final String TAG_STASH = "returncapsule_anchor_stash";

    private AnchorProtectionEvents() {
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            restoreStash(player);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            restoreStash(player);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        CompoundTag original = event.getOriginal().getPersistentData();
        if (original.contains(TAG_STASH, Tag.TAG_LIST)) {
            event.getEntity().getPersistentData()
                    .put(TAG_STASH, original.getList(TAG_STASH, Tag.TAG_COMPOUND).copy());
        }
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (!stack.is(ModItems.STANDARD_STORAGE_ANCHOR.get())) {
                continue;
            }
            stash(player, stack.copy());
            drop.setItem(ItemStack.EMPTY);
        }
        event.getDrops().removeIf(drop -> drop.getItem().isEmpty());
        restoreStash(player);
    }

    /** Hands a destroyed anchor back to the nearest player; false when nobody is close enough. */
    public static boolean rescue(ItemEntity item) {
        ItemStack stack = item.getItem();
        if (!stack.is(ModItems.STANDARD_STORAGE_ANCHOR.get()) || !(item.level() instanceof ServerLevel level)) {
            return false;
        }
        Player nearest = level.getNearestPlayer(item, 64.0D);
        if (!(nearest instanceof ServerPlayer player)) {
            return false;
        }
        stash(player, stack.copy());
        item.setItem(ItemStack.EMPTY);
        item.discard();
        restoreStash(player);
        return true;
    }

    private static void stash(ServerPlayer player, ItemStack stack) {
        CompoundTag data = player.getPersistentData();
        ListTag list = data.getList(TAG_STASH, Tag.TAG_COMPOUND);
        list.add(stack.save(new CompoundTag()));
        data.put(TAG_STASH, list);
    }

    private static void restoreStash(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        ListTag list = data.getList(TAG_STASH, Tag.TAG_COMPOUND);
        if (list.isEmpty()) {
            return;
        }
        for (int index = list.size() - 1; index >= 0; index--) {
            ItemStack stack = ItemStack.of(list.getCompound(index));
            if (player.getInventory().add(stack)) {
                list.remove(index);
            }
        }
        data.put(TAG_STASH, list);
    }
}
