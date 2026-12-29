package com.curiats.iramskr.mixin;

import java.lang.reflect.Field;
import java.util.function.Predicate;

import net.minecraft.core.IdMap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "me.jellysquid.mods.lithium.common.world.chunk.LithiumHashPalette", remap = false)
public class HariumPaletteNullStateMixin {
    private static Field iramskr$entries;

    private static Field iramskr$idList;

    private static boolean iramskr$resolved;

    @Inject(method = {"valueFor", "m_5795_"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void iramskr$airForMissingEntry(int id, CallbackInfoReturnable<Object> info) {
        Object[] entries = iramskr$entries(this);
        if (entries == null || !iramskr$isBlockPalette(this, entries)) {
            return;
        }
        if (id >= 0 && id < entries.length && entries[id] != null) {
            return;
        }
        BlockState air = Blocks.AIR.defaultBlockState();
        if (id >= 0 && id < entries.length) {
            entries[id] = air;
        }
        info.setReturnValue(air);
    }

    @Inject(method = {"hasAny", "m_6419_"}, at = @At("HEAD"), require = 0)
    private void iramskr$fillNullEntries(Predicate<Object> predicate,
                                               CallbackInfoReturnable<Boolean> info) {
        Object[] entries = iramskr$entries(this);
        if (entries == null || !iramskr$isBlockPalette(this, entries)) {
            return;
        }
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int index = 0; index < entries.length; index++) {
            if (entries[index] == null) {
                entries[index] = air;
            }
        }
    }

    private static Object[] iramskr$entries(Object palette) {
        try {
            if (!iramskr$resolved) {
                iramskr$resolved = true;
                Class<?> type = palette.getClass();
                while (type != null && iramskr$entries == null) {
                    for (Field field : type.getDeclaredFields()) {
                        if (iramskr$entries == null && field.getType().isArray()
                                && !field.getType().getComponentType().isPrimitive()) {
                            field.setAccessible(true);
                            iramskr$entries = field;
                        }
                        if (iramskr$idList == null && IdMap.class.isAssignableFrom(field.getType())) {
                            field.setAccessible(true);
                            iramskr$idList = field;
                        }
                    }
                    type = type.getSuperclass();
                }
            }
            if (iramskr$entries == null) {
                return null;
            }
            Object value = iramskr$entries.get(palette);
            return value instanceof Object[] array ? array : null;
        } catch (Throwable throwable) {
            iramskr$resolved = true;
            return null;
        }
    }

    private static boolean iramskr$isBlockPalette(Object palette, Object[] entries) {
        for (Object entry : entries) {
            if (entry != null) {
                return entry instanceof BlockState;
            }
        }
        if (iramskr$idList != null) {
            try {
                Object idList = iramskr$idList.get(palette);
                if (idList instanceof IdMap<?> idMap) {
                    return idMap.byId(0) instanceof BlockState;
                }
            } catch (Throwable ignored) {
            }
        }
        return false;
    }
}
