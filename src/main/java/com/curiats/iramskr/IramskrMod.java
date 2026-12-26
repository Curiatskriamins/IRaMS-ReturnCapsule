package com.curiats.iramskr;

import com.curiats.iramskr.compat.CuriosBridge;
import com.curiats.iramskr.compat.BunkerCoreCompat;
import com.curiats.iramskr.network.ModNetwork;
import com.curiats.iramskr.registry.ModBlockEntities;
import com.curiats.iramskr.registry.ModBlocks;
import com.curiats.iramskr.registry.ModEffects;
import com.curiats.iramskr.registry.ModEntities;
import com.curiats.iramskr.registry.ModItems;
import com.curiats.iramskr.registry.ModLootEntries;
import com.curiats.iramskr.registry.ModMenus;
import com.curiats.iramskr.registry.ModParticles;
import com.curiats.iramskr.registry.ModSounds;
import com.curiats.iramskr.registry.ModTabs;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(IramskrMod.MODID)
@SuppressWarnings({"removal"})
public final class IramskrMod {
    public static final String MODID = "iramskr";
    public static final Logger LOGGER = LogUtils.getLogger();

    public IramskrMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModEffects.EFFECTS.register(modBus);
        ModParticles.PARTICLES.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        ModTabs.TABS.register(modBus);
        ModLootEntries.ENTRY_TYPES.register(modBus);
        ModNetwork.register();

        modBus.addListener(CuriosBridge::bootstrap);
        modBus.addListener(BunkerCoreCompat::bootstrap);

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        MinecraftForge.EVENT_BUS.register(this);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.tryBuild(MODID, path);
    }
}
