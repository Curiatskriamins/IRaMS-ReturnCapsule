package com.curiats.returncapsule.item;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.event.DownedState;
import com.curiats.returncapsule.event.ProtectionSetMarker;
import com.curiats.returncapsule.registry.ModArmorMaterials;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class HumanoidArmorItem extends ArmorItem implements ProtectionSetMarker {
    public HumanoidArmorItem(ArmorItem.Type type, Item.Properties properties) {
        super(ModArmorMaterials.BASE_HUMANOID, type, properties);
    }

    @Override
    @Nullable
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        int layer = slot == EquipmentSlot.LEGS ? 2 : 1;
        boolean downed = entity instanceof LivingEntity living
                && DownedState.isDowned(living);
        return ReturnCapsuleMod.MODID + ":textures/models/armor/base_humanoid_layer_" + layer
                + (downed ? "_downed" : "") + ".png";
    }

    @Override
    public ItemStack getDefaultInstance() {
        return stamp(super.getDefaultInstance());
    }

    @Override
    public void onCraftedBy(ItemStack stack, Level level, Player player) {
        stamp(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!isUnbreakable(stack)) {
            stamp(stack);
        }
    }

    @Override
    public boolean canBeDepleted() {
        return false;
    }

    @Override
    public boolean isDamageable(ItemStack stack) {
        return false;
    }

    private static boolean isUnbreakable(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean("Unbreakable");
    }

    private static ItemStack stamp(ItemStack stack) {
        stack.getOrCreateTag().putBoolean("Unbreakable", true);
        return stack;
    }
}
