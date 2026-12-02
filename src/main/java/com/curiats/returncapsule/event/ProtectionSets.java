package com.curiats.returncapsule.event;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class ProtectionSets {
    public static boolean isProtected(LivingEntity entity) {
        if (entity instanceof Player player && player.getInventory() == null) {
            return false;
        }
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (!(entity.getItemBySlot(slot).getItem() instanceof ProtectionSetMarker)) {
                return false;
            }
        }
        return true;
    }

    private ProtectionSets() {
    }
}
