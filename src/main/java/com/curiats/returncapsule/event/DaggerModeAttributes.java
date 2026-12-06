package com.curiats.returncapsule.event;

import java.util.UUID;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.item.AdvancedDaggerItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DaggerModeAttributes {
    private static final UUID REACH_ID = UUID.fromString("b7e1c2d3-4a56-4789-9abc-def012345678");

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        if (event.getSlotType() != EquipmentSlot.MAINHAND
                || !(event.getItemStack().getItem() instanceof AdvancedDaggerItem)
                || !AdvancedDaggerItem.corrosionMode(event.getItemStack())) {
            return;
        }
        event.addModifier(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(
                REACH_ID, "returncapsule:corrosion_reach", 30.0D, AttributeModifier.Operation.ADDITION));
    }

    private DaggerModeAttributes() {
    }
}
