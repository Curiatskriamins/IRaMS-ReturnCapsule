package com.curiats.iramskr.registry;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.entity.humanoid.HumanoidProfile;
import com.curiats.iramskr.entity.humanoid.NeutralHumanoid;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModEntityAttributes {
    @SubscribeEvent
    public static void onEntityAttributeCreation(EntityAttributeCreationEvent event) {
        event.put(ModEntities.BASE_HUMANOID.get(),
                NeutralHumanoid.createAttributes(HumanoidProfile.BASE).build());
    }

    private ModEntityAttributes() {
    }
}
