package com.curiats.iramskr.mixin;

import com.google.common.collect.ImmutableMap;
import com.mojang.serialization.codecs.BaseMapCodec;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(BaseMapCodec.class)
public class DataMapDuplicateKeyMixin {
    @Redirect(
            method = "decode",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/google/common/collect/ImmutableMap$Builder;build()Lcom/google/common/collect/ImmutableMap;"),
            remap = false,
            require = 0)
    private ImmutableMap<Object, Object> iramskr$keepLast(ImmutableMap.Builder<Object, Object> builder) {
        return builder.buildKeepingLast();
    }
}
