package com.curiats.iramskr.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.MixinEnvironment;

/**
 * The Primal Winter: Reimagined dev build adds a tickChunk @Redirect that
 * collides with Serene Seasons' existing tickChunk @Redirect. Mixin skips the
 * later redirector, and Serene Seasons' defaultRequire=1 turns that known
 * conflict into an InjectionError. When both configs are present, keep the
 * existing redirect winner and let skipped optional injections fail soft.
 *
 * Mixin's config classes are in a non-exported module package, so field access
 * falls back to Unsafe when ordinary reflection is not accessible.
 */
final class WinterPrecipitationCompat {
    private static final Logger LOGGER = LoggerFactory.getLogger("iramskr");
    private static final String SERENE_SEASONS = "sereneseasons.mixins.json";
    private static final String PRIMAL_WINTER = "primalwinter.common.mixins.json";

    private WinterPrecipitationCompat() {
    }

    static void relaxCurrentRequirements() {
        try {
            relax(MixinEnvironment.getCurrentEnvironment().getActiveTransformer());
        } catch (Throwable throwable) {
            LOGGER.warn("[IRaMS] Primal Winter / Serene Seasons compatibility could not be applied", throwable);
        }
    }

    static boolean relax(Object transformer) throws Exception {
        if (transformer == null) {
            return false;
        }
        Object processor = getObject(transformer, "processor");
        if (processor == null) {
            return false;
        }
        Object sereneSeasons = null;
        Object primalWinter = null;
        List<Object> configs = new ArrayList<>();
        addAll(configs, getObject(processor, "pendingConfigs"));
        addAll(configs, getObject(processor, "configs"));
        for (Object config : configs) {
            Object name = getObject(config, "name");
            if (SERENE_SEASONS.equals(name)) {
                sereneSeasons = config;
            } else if (PRIMAL_WINTER.equals(name)) {
                primalWinter = config;
            }
        }
        if (sereneSeasons == null || primalWinter == null) {
            return false;
        }
        boolean changed = setDefaultRequire(sereneSeasons, 0);
        changed |= setDefaultRequire(primalWinter, 0);
        if (changed) {
            LOGGER.info("[IRaMS] Primal Winter / Serene Seasons tickChunk redirect conflict detected; "
                    + "treating skipped optional injections as non-fatal while keeping the active redirect");
        }
        return changed;
    }

    private static void addAll(List<Object> target, Object source) {
        if (source instanceof List<?> list) {
            for (Object value : list) {
                if (value != null) {
                    target.add(value);
                }
            }
        }
    }

    private static boolean setDefaultRequire(Object config, int value) throws Exception {
        Object injectorOptions = getObject(config, "injectorOptions");
        if (injectorOptions == null || getInt(injectorOptions, "defaultRequireValue") == value) {
            return false;
        }
        putInt(injectorOptions, "defaultRequireValue", value);
        return true;
    }

    private static Field iramskr$field(Class<?> type, String name) throws NoSuchFieldException {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(type.getName() + "." + name);
    }

    private static Object getObject(Object owner, String name) throws Exception {
        Field field = iramskr$field(owner.getClass(), name);
        try {
            field.setAccessible(true);
            return field.get(owner);
        } catch (Throwable inaccessible) {
            return iramskr$unsafeGet(field, owner);
        }
    }

    private static int getInt(Object owner, String name) throws Exception {
        Field field = iramskr$field(owner.getClass(), name);
        try {
            field.setAccessible(true);
            return field.getInt(owner);
        } catch (Throwable inaccessible) {
            return ((Number) iramskr$unsafeGetInt.invoke(iramskr$unsafe, owner, iramskr$offset(field))).intValue();
        }
    }

    private static void putInt(Object owner, String name, int value) throws Exception {
        Field field = iramskr$field(owner.getClass(), name);
        try {
            field.setAccessible(true);
            field.setInt(owner, value);
        } catch (Throwable inaccessible) {
            iramskr$unsafePutInt.invoke(iramskr$unsafe, owner, iramskr$offset(field), value);
        }
    }

    private static Object iramskr$unsafeGet(Field field, Object owner) throws Exception {
        return iramskr$unsafeGetObject.invoke(iramskr$unsafe, owner, iramskr$offset(field));
    }

    private static long iramskr$offset(Field field) throws Exception {
        return ((Number) iramskr$unsafeOffset.invoke(iramskr$unsafe, field)).longValue();
    }

    private static Object iramskr$unsafe;
    private static Method iramskr$unsafeOffset;
    private static Method iramskr$unsafeGetObject;
    private static Method iramskr$unsafeGetInt;
    private static Method iramskr$unsafePutInt;

    static {
        try {
            Class<?> unsafeType = Class.forName("sun.misc.Unsafe");
            Field theUnsafe = unsafeType.getDeclaredField("theUnsafe");
            theUnsafe.setAccessible(true);
            iramskr$unsafe = theUnsafe.get(null);
            iramskr$unsafeOffset = unsafeType.getMethod("objectFieldOffset", Field.class);
            iramskr$unsafeGetObject = unsafeType.getMethod("getObject", Object.class, long.class);
            iramskr$unsafeGetInt = unsafeType.getMethod("getInt", Object.class, long.class);
            iramskr$unsafePutInt = unsafeType.getMethod("putInt", Object.class, long.class, int.class);
        } catch (Throwable unavailable) {
            iramskr$unsafe = null;
        }
    }
}
