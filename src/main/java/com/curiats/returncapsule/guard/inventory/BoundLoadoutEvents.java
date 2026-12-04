package com.curiats.returncapsule.guard.inventory;
import com.curiats.returncapsule.guard.context.TickingContext;
import com.curiats.returncapsule.guard.inventory.BoundLoadoutEvents;


import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.util.BoundLoadout;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BoundLoadoutEvents {
    private record Tracked(ResourceKey<Level> dimension, UUID id) {
    }

    private static final Set<Tracked> ITEMS = ConcurrentHashMap.newKeySet();

    private static int tick;

    private BoundLoadoutEvents() {
    }

    public static boolean rescue(ItemEntity item) {
        if (!(item.level() instanceof ServerLevel level)) {
            return false;
        }
        ItemStack stack = item.getItem();
        UUID owner = BoundLoadout.boundOwner(stack);
        if (owner == null) {
            return false;
        }
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);
        if (player == null || player.isDeadOrDying() || player.getHealth() <= 0.0F) {
            return false;
        }
        ItemStack copy = stack.copy();
        if (!hasSame(player, copy) && !player.getInventory().add(copy)) {
            player.drop(copy, false);
        }
        item.setItem(ItemStack.EMPTY);
        item.discard();
        return true;
    }

    private static boolean hasSame(ServerPlayer player, ItemStack stack) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack existing = player.getInventory().getItem(i);
            if (!existing.isEmpty() && ItemStack.isSameItemSameTags(existing, stack)) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || event.getSlot().getType() != EquipmentSlot.Type.ARMOR) {
            return;
        }
        if (!BoundLoadout.isBoundTo(event.getFrom(), player) || BoundLoadout.isBoundTo(event.getTo(), player)) {
            return;
        }
        var actor = com.curiats.returncapsule.guard.context.TickingContext.current();
        if (actor instanceof net.minecraft.world.entity.LivingEntity living
                && !(living instanceof net.minecraft.world.entity.player.Player)) {
            MinecraftServer server = player.getServer();
            if (server != null) {
                server.execute(() -> {
                    if (!rescueTracked(player)) {
                        BoundLoadout.restoreArmor(player);
                    }
                });
            }
        }
    }

    private static boolean rescueTracked(ServerPlayer player) {
        net.minecraft.server.MinecraftServer server = player.getServer();
        if (server == null) {
            return false;
        }
        for (Tracked key : ITEMS) {
            ServerLevel level = server.getLevel(key.dimension());
            if (level == null || !(level.getEntity(key.id()) instanceof ItemEntity item) || !item.isAlive()) {
                continue;
            }
            if (BoundLoadout.isBoundTo(item.getItem(), player) && rescue(item)) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        ItemEntity item = event.getEntity();
        if (BoundLoadout.isBound(item.getItem())) {
            track(item);
        }
    }

    @SubscribeEvent
    public static void onItemJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ItemEntity item)) {
            return;
        }
        if (BoundLoadout.isBound(item.getItem())) {
            var actor = com.curiats.returncapsule.guard.context.TickingContext.current();
            if (actor instanceof net.minecraft.world.entity.LivingEntity living
                    && !(living instanceof net.minecraft.world.entity.player.Player)
                    && rescue(item)) {
                return;
            }
            track(item);
        }
    }

    @SubscribeEvent
    public static void onItemLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ItemEntity item)) {
            return;
        }
        ITEMS.remove(new Tracked(event.getLevel().dimension(), item.getUUID()));
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        CompoundTag original = event.getOriginal().getPersistentData();
        CompoundTag target = event.getEntity().getPersistentData();
        for (String key : new String[]{"returncapsule_loadout_stacks", "returncapsule_loadout_granted",
                "returncapsule_loadout_opened"}) {
            if (original.contains(key, Tag.TAG_ANY_NUMERIC) || original.contains(key)) {
                target.put(key, original.get(key).copy());
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
    }

    private static void track(ItemEntity item) {
        ITEMS.add(new Tracked(item.level().dimension(), item.getUUID()));
    }

    private static void liftVoidItems(MinecraftServer server) {
        if (ITEMS.isEmpty()) {
            return;
        }
        ITEMS.removeIf(key -> {
            ServerLevel level = server.getLevel(key.dimension());
            if (level == null) {
                return true;
            }
            if (!(level.getEntity(key.id()) instanceof ItemEntity item) || !item.isAlive()) {
                return true;
            }
            if (!BoundLoadout.isBound(item.getItem())) {
                return true;
            }
            double floor = level.getMinBuildHeight() + 2.0D;
            if (item.getY() < floor) {
                item.setPos(item.getX(), floor, item.getZ());
                item.setDeltaMovement(0.0D, 0.25D, 0.0D);
                item.hasImpulse = true;
            }
            return false;
        });
    }
}
