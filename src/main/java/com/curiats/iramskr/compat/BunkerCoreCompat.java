package com.curiats.iramskr.compat;

import java.lang.reflect.Field;
import java.util.Map;

import com.curiats.iramskr.IramskrMod;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

public final class BunkerCoreCompat {
    private static final String CONFIG = "org.com.bunkercore.config.BunkerCoreConfig";
    private static final String REGISTER = "org.com.bunkercore.config.AutoConfigRegister";

    public static void bootstrap(FMLCommonSetupEvent event) {
        event.enqueueWork(BunkerCoreCompat::installFallback);
    }

    private static void installFallback() {
        if (!ModList.get().isLoaded("bunkercore")) {
            return;
        }
        try {
            Class<?> configClass = Class.forName(CONFIG);
            Class<?> registerClass = Class.forName(REGISTER);
            Field field = registerClass.getDeclaredField("CONFIG_INSTANCES");
            field.setAccessible(true);
            Object value = field.get(null);
            if (!(value instanceof Map<?, ?> raw)) {
                return;
            }
            Map<Object, Object> configs = (Map<Object, Object>) raw;
            synchronized (configs) {
                if (configs.containsKey(configClass)) {
                    return;
                }
                Object config = configClass.getDeclaredConstructor().newInstance();
                configs.put(configClass, config);
                IramskrMod.LOGGER.warn(
                        "[compat] BunkerCore config was not loaded; installed default config fallback");
            }
        } catch (Throwable exception) {
            IramskrMod.LOGGER.warn("[compat] BunkerCore config fallback failed", exception);
        }
    }

    private BunkerCoreCompat() {
    }
}
