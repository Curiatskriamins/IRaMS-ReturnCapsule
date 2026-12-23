package com.curiats.iramskr.mixin;

import net.minecraft.core.IdMap;
import net.minecraft.world.level.chunk.HashMapPalette;
import net.minecraft.world.level.chunk.LinearPalette;
import net.minecraft.world.level.chunk.SingleValuePalette;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({SingleValuePalette.class, LinearPalette.class, HashMapPalette.class})
public abstract class PaletteReadFallbackMixin {
    @Redirect(method = "read",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/core/IdMap;byIdOrThrow(I)Ljava/lang/Object;"),
            require = 1)
    private Object iramskr$fallbackToAir(IdMap<?> registry, int id) {
        Object value = registry.byId(id);
        return value != null ? value : registry.byId(0);
    }
}
