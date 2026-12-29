package com.curiats.iramskr.client;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.entity.BoomClientHooks;
import com.curiats.iramskr.entity.CapsuleClientHooks;
import com.curiats.iramskr.item.BrokenCrystalTooltipData;
import com.curiats.iramskr.item.AdvancedDaggerItem;
import com.curiats.iramskr.registry.ModBlockEntities;
import com.curiats.iramskr.registry.ModEntities;
import com.curiats.iramskr.registry.ModItems;
import com.curiats.iramskr.registry.ModMenus;
import com.curiats.iramskr.util.AnchorStorage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {
    }

    @SubscribeEvent
    public static void registerTooltipFactories(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(BrokenCrystalTooltipData.class,
                data -> new BrokenCrystalTooltip.Renderer(Minecraft.getInstance().font));
        BrokenCrystalTooltip.setCustomTooltipAvailable(true);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.SUPPLY_CAPSULE.get(), SupplyCapsuleRenderer::new);
        event.registerEntityRenderer(ModEntities.TRANSPORT_CAPSULE.get(), MannedCapsuleRenderer::new);
        event.registerEntityRenderer(ModEntities.BOOM.get(), BoomRenderer::new);
        event.registerEntityRenderer(ModEntities.BASE_HUMANOID.get(), HumanoidRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.CAPSULE.get(), CapsuleBlockRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.MANNED_CAPSULE.get(), CapsuleBlockRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TRANSPORT_MARKER.get(), TransportMarkerRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.GLOW.get(), BlockGlowRenderer::new);
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModMenus.CAPSULE.get(), CapsuleScreen::new);
            ItemProperties.register(
                    ModItems.STANDARD_STORAGE_ANCHOR.get(),
                    IramskrMod.id("stored"),
                    (stack, level, entity, seed) -> AnchorStorage.count(stack));
            ItemProperties.register(
                    ModItems.ADVANCED_DAGGER.get(),
                    IramskrMod.id("corrosion"),
                    (stack, level, entity, seed) ->
                            AdvancedDaggerItem.corrosionMode(stack) ? 1.0F : 0.0F);

            CapsuleClientHooks.install(ClientTrail::onFallingTick);
            BoomClientHooks.install(BoomClientTrail::onTick);
            });
    }

    @SubscribeEvent
    public static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new SimplePreparableReloadListener<Void>() {
            @Override
            protected Void prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
                return null;
            }

            @Override
            protected void apply(Void unused, ResourceManager resourceManager, ProfilerFiller profiler) {
                SupplyCapsuleGeoModel.reload();
                MannedCapsuleGeoModel.reload();
                BoomGeoModel.reload();
                BrokenCrystalTooltip.reload(resourceManager);
            }
        });
    }

}
