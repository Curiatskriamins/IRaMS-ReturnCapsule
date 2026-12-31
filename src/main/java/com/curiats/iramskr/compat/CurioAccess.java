package com.curiats.iramskr.compat;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

/**
 * Common activation check for the mod's Curios-tagged items.
 *
 * With Curios installed an item counts as active while it is equipped in a Curios
 * slot. When Curios is not installed, a copy carried in the player's inventory
 * counts instead, so the same items keep working without the API. Items that
 * deliberately work while carried (for example the Polycrystalline Matrix Core)
 * can use {@link #isCarried(Player, Item)} directly.
 */
public final class CurioAccess {
    private static final String CURIOS_MOD_ID = "curios";

    public static boolean isCuriosLoaded() {
        return ModList.get().isLoaded(CURIOS_MOD_ID);
    }

    public static boolean isEquipped(Player player, Item item) {
        if (player == null || item == null) {
            return false;
        }
        if (isCuriosLoaded()) {
            return !CuriosBridge.findEquipped(player, item).isEmpty();
        }
        return isCarried(player, item);
    }

    public static boolean isCarried(Player player, Item item) {
        if (player == null || item == null) {
            return false;
        }
        Inventory inventory = player.getInventory();
        if (inventory == null) {
            return false;
        }
        for (int slot = 0, size = inventory.getContainerSize(); slot < size; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(item)) {
                return true;
            }
        }
        return false;
    }

    private CurioAccess() {
    }
}
