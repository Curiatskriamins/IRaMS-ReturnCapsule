package com.curiats.returncapsule.client;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.compat.gecko.GeckoOrderMark;
import com.curiats.returncapsule.compat.mobends.MobendsAddon;
import com.curiats.returncapsule.entity.BoomClientHooks;
import com.curiats.returncapsule.entity.CapsuleClientHooks;
import com.curiats.returncapsule.item.AdvancedDaggerItem;
import com.curiats.returncapsule.registry.ModBlockEntities;
import com.curiats.returncapsule.registry.ModEntities;
import com.curiats.returncapsule.registry.ModItems;
import com.curiats.returncapsule.registry.ModMenus;
import com.curiats.returncapsule.util.AnchorStorage;
import java.lang.reflect.Field;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {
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
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModMenus.CAPSULE.get(), CapsuleScreen::new);
            ItemProperties.register(
                    ModItems.STANDARD_STORAGE_ANCHOR.get(),
                    ReturnCapsuleMod.id("stored"),
                    (stack, level, entity, seed) -> AnchorStorage.count(stack));
            ItemProperties.register(
                    ModItems.ADVANCED_DAGGER.get(),
                    ReturnCapsuleMod.id("corrosion"),
                    (stack, level, entity, seed) ->
                            AdvancedDaggerItem.corrosionMode(stack) ? 1.0F : 0.0F);

            CapsuleClientHooks.install(ClientTrail::onFallingTick);
            BoomClientHooks.install(BoomClientTrail::onTick);
            MobendsAddon.registerIfPresent();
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
            }
        });
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        if (!ModList.get().isLoaded("geckolib")) {
            return;
        }
        int total = 0;
        int attached = 0;
        for (EntityRenderer<?> renderer : entityRenderers(event)) {
            total++;
            if (GeckoOrderMark.isGecko(renderer)) {
                GeckoOrderMark.attach(renderer);
                attached++;
            }
        }
        }

    @SuppressWarnings("unchecked")
    private static Collection<EntityRenderer<?>> entityRenderers(EntityRenderersEvent.AddLayers event) {
        try {
            Field field = EntityRenderersEvent.AddLayers.class.getDeclaredField("renderers");
            field.setAccessible(true);
            Map<EntityType<?>, EntityRenderer<?>> map =
                    (Map<EntityType<?>, EntityRenderer<?>>) field.get(event);
            return map == null ? List.of() : map.values();
        } catch (Throwable throwable) {
            ReturnCapsuleMod.LOGGER.warn("[order_mark] geckolib renderers unavailable: {}",
                    throwable.toString());
            return List.of();
        }
    }
}
