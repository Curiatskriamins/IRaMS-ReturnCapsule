package com.curiats.iramskr.compat.entityculling;

import java.lang.reflect.Field;
import java.util.Set;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.registry.ModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EntityCullingCompat {
    private static final String BASE = "dev.tr7zw.entityculling.EntityCullingModBase";
    private static final String MOD = "entityculling";

    @SubscribeEvent
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void clientSetup(FMLClientSetupEvent event) {
        if (!ModList.get().isLoaded(MOD)) {
            return;
        }
        try {
            Class<?> base = Class.forName(BASE);
            Object instance = base.getField("instance").get(null);
            if (instance == null) {
                return;
            }
            EntityType<?> boom = ModEntities.BOOM.get();
            add(base.getField("entityWhitelist"), instance, boom);
            add(base.getField("tickCullWhitelists"), instance, boom);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void add(Field field, Object instance, EntityType<?> type) throws IllegalAccessException {
        Object value = field.get(instance);
        if (value instanceof Set set) {
            set.add(type);
        }
    }

    private EntityCullingCompat() {
    }
}
