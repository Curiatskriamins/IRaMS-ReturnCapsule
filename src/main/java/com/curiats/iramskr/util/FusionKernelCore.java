package com.curiats.iramskr.util;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.registry.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.ModList;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FusionKernelCore {
    private static final Map<UUID, Long> CURIO_TICK = new ConcurrentHashMap<>();
    private static final String TEMPORARY_UNBREAKABLE = "iramskr_fusion_kernel_unbreakable";
    private static final String UNBREAKABLE = "Unbreakable";

    public static void noteCurio(Player player) {
        if (player != null && !player.level().isClientSide) {
            CURIO_TICK.put(player.getUUID(), player.level().getGameTime());
        }
    }

    public static void clear(Player player) {
        if (player != null) {
            CURIO_TICK.remove(player.getUUID());
        }
    }

    public static boolean isActive(Player player) {
        if (player == null) {
            return false;
        }
        if (!ModList.get().isLoaded("curios")) {
            for (ItemStack stack : player.getInventory().items) {
                if (stack.is(ModItems.FUSION_KERNEL.get())) {
                    return true;
                }
            }
            return player.getOffhandItem().is(ModItems.FUSION_KERNEL.get());
        }
        Long tick = CURIO_TICK.get(player.getUUID());
        long now = player.level().getGameTime();
        return tick != null && now >= tick && now - tick <= 2L;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        Inventory inventory = player.getInventory();
        boolean active = isActive(player);
        if (active) {
            removeTemporaryFromMenu(player, inventory);
            for (ItemStack stack : inventory.armor) {
                applyTemporaryUnbreakable(stack);
            }
            if (player.tickCount % 20 == 0) {
                repairInventory(inventory);
            }
        } else {
            removeTemporaryFromInventory(inventory);
            removeTemporaryFromMenu(player, null);
        }
    }

    private static void repairInventory(Inventory inventory) {
        for (ItemStack stack : inventory.items) {
            repair(stack);
        }
        for (ItemStack stack : inventory.offhand) {
            repair(stack);
        }
    }

    private static void repair(ItemStack stack) {
        if (stack.isEmpty() || !stack.isDamageableItem() || !stack.isDamaged()) {
            return;
        }
        int amount = Math.max(1, (int) Math.ceil(stack.getMaxDamage() * 0.01D));
        stack.setDamageValue(Math.max(0, stack.getDamageValue() - amount));
    }

    private static void applyTemporaryUnbreakable(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ArmorItem)) {
            stripTemporary(stack);
            return;
        }
        CompoundTag tag = stack.getTag();
        if (tag != null && (tag.getBoolean(TEMPORARY_UNBREAKABLE) || tag.getBoolean(UNBREAKABLE))) {
            return;
        }
        stack.getOrCreateTag().putBoolean(UNBREAKABLE, true);
        stack.getOrCreateTag().putBoolean(TEMPORARY_UNBREAKABLE, true);
    }

    private static void removeTemporaryFromInventory(Inventory inventory) {
        removeTemporary(inventory.items);
        removeTemporary(inventory.offhand);
        removeTemporary(inventory.armor);
    }

    private static void removeTemporary(NonNullList<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            stripTemporary(stack);
        }
    }

    private static void removeTemporaryFromMenu(ServerPlayer player, Inventory wornArmor) {
        AbstractContainerMenu menu = player.containerMenu;
        if (menu == null) {
            return;
        }
        if (wornArmor == null) {
            for (Slot slot : menu.slots) {
                stripTemporary(slot.getItem());
            }
            stripTemporary(menu.getCarried());
            return;
        }
        Set<ItemStack> armorStacks = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        for (ItemStack stack : wornArmor.armor) {
            if (!stack.isEmpty()) {
                armorStacks.add(stack);
            }
        }
        for (Slot slot : menu.slots) {
            ItemStack stack = slot.getItem();
            if (!armorStacks.contains(stack)) {
                stripTemporary(stack);
            }
        }
        ItemStack carried = menu.getCarried();
        if (!armorStacks.contains(carried)) {
            stripTemporary(carried);
        }
    }

    private static void stripTemporary(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()) {
            return;
        }
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.getBoolean(TEMPORARY_UNBREAKABLE)) {
            tag.remove(TEMPORARY_UNBREAKABLE);
            tag.remove(UNBREAKABLE);
        }
    }

    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        stripTemporary(event.getEntity().getItem());
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        for (ItemEntity drop : event.getDrops()) {
            stripTemporary(drop.getItem());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            removeTemporaryFromInventory(player.getInventory());
            removeTemporaryFromMenu(player, null);
        }
        clear(event.getEntity());
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        clear(event.getEntity());
        clear(event.getOriginal());
    }

    private FusionKernelCore() {
    }
}
