package com.curiats.iramskr.compat;

import java.lang.reflect.Field;

import net.minecraftforge.registries.RegistryObject;

public final class EyelibRegistryGuard {
    private static final String OWNER = "io.github.tt432.eyelib.bridge.capability.adapter.EyelibAttachableData";

    private static boolean resolved;

    private static boolean syncedState = true;

    private static boolean behaviorData = true;

    private EyelibRegistryGuard() {
    }

    public static boolean hasSyncedState() {
        resolve();
        return syncedState;
    }

    public static boolean hasBehaviorData() {
        resolve();
        return behaviorData;
    }

    private static void resolve() {
        if (resolved) {
            return;
        }
        resolved = true;
        Class<?> owner;
        try {
            owner = Class.forName(OWNER);
        } catch (Throwable throwable) {
            return;
        }
        syncedState = present(owner, "SYNCED_BEHAVIOR_STATE");
        behaviorData = present(owner, "ENTITY_BEHAVIOR_DATA");
    }

    private static boolean present(Class<?> owner, String name) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            Object value = field.get(null);
            if (value instanceof RegistryObject<?> object) {
                return object.isPresent();
            }
            return true;
        } catch (Throwable throwable) {
            return true;
        }
    }
}
