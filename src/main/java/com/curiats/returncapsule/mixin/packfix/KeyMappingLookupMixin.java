package com.curiats.returncapsule.mixin.packfix;

import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyMappingLookup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.EnumMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/**
 * Pack level fix for a boot crash in Forge 1.20.1.
 *
 * KeyMappingLookup keeps a plain HashMap per modifier, while mod loading runs on
 * ForkJoinPool workers and several mods register key mappings in parallel. The
 * HashMap then trips its own concurrent modification check inside computeIfAbsent,
 * the static initialiser of the registering mod throws ExceptionInInitializerError
 * and that mod fails to load.
 *
 * Two small changes, both on Forge classes (remap = false):
 *  1. the per-modifier map stored by the static initialiser becomes concurrent;
 *  2. the list produced by computeIfAbsent becomes copy on write, so concurrent
 *     add() calls cannot corrupt it either.
 *
 * A @Redirect with target NEW was deliberately avoided: Mixin requires such a factory
 * to return the exact constructed type, which cannot express a swap from HashMap to
 * ConcurrentHashMap.
 */
@Mixin(value = KeyMappingLookup.class, remap = false)
public class KeyMappingLookupMixin {
    private KeyMappingLookupMixin() {
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Redirect(method = "<clinit>", remap = false, require = 0,
            at = @At(value = "INVOKE",
                    target = "Ljava/util/EnumMap;put(Ljava/lang/Enum;Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object returncapsule$concurrentValues(EnumMap target, Enum key, Object value) {
        return target.put(key, new ConcurrentHashMap<>());
    }

    @ModifyArg(method = "put", remap = false, require = 0, index = 1,
            at = @At(value = "INVOKE",
                    target = "Ljava/util/Map;computeIfAbsent(Ljava/lang/Object;Ljava/util/function/Function;)Ljava/lang/Object;"))
    private Function<Object, Object> returncapsule$copyOnWriteList(Function<Object, Object> original) {
        return key -> new CopyOnWriteArrayList<KeyMapping>();
    }
}
