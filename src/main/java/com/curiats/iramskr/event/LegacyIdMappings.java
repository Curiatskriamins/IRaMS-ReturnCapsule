package com.curiats.iramskr.event;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.registry.ModBlocks;
import com.curiats.iramskr.registry.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.MissingMappingsEvent;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LegacyIdMappings {
    private static final ResourceLocation LEGACY_CONSOLE = IramskrMod.id("control_console");

    private LegacyIdMappings() {
    }

    @SubscribeEvent
    public static void onMissingMappings(MissingMappingsEvent event) {
        for (MissingMappingsEvent.Mapping<Block> mapping
                : event.getMappings(Registries.BLOCK, IramskrMod.MODID)) {
            if (LEGACY_CONSOLE.equals(mapping.getKey())) {
                mapping.remap(ModBlocks.INTEGRATED_SPACE_CENTER_CONSOLE.get());
            }
        }
        for (MissingMappingsEvent.Mapping<Item> mapping
                : event.getMappings(Registries.ITEM, IramskrMod.MODID)) {
            if (LEGACY_CONSOLE.equals(mapping.getKey())) {
                mapping.remap(ModItems.INTEGRATED_SPACE_CENTER_CONSOLE.get());
            }
            switch (mapping.getKey().getPath()) {
                case "base_humanoid_helmet" -> mapping.remap(ModItems.STANDARD_ISSUE_HELMET.get());
                case "base_humanoid_chestplate" -> mapping.remap(ModItems.STANDARD_ISSUE_CHESTPLATE.get());
                case "base_humanoid_leggings" -> mapping.remap(ModItems.STANDARD_ISSUE_LEGGINGS.get());
                case "base_humanoid_boots" -> mapping.remap(ModItems.STANDARD_ISSUE_BOOTS.get());
                default -> {
                }
            }
        }
    }
}
