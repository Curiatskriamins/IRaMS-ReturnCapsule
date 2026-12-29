package com.curiats.iramskr.mixin;

import java.util.BitSet;

import net.minecraftforge.registries.ForgeRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ForgeRegistry.class)
public class ForgeRegistryIdGuardMixin {
    @Redirect(
            method = "add(ILnet/minecraft/resources/ResourceLocation;Ljava/lang/Object;Ljava/lang/String;)I",
            at = @At(value = "INVOKE", target = "Ljava/util/BitSet;nextClearBit(I)I"),
            remap = false,
            require = 0)
    private int returncapsule$clearBitFromZero(BitSet set, int from) {
        return set.nextClearBit(Math.max(0, from));
    }

    @Redirect(
            method = "add(ILnet/minecraft/resources/ResourceLocation;Ljava/lang/Object;Ljava/lang/String;)I",
            at = @At(value = "INVOKE", target = "Ljava/util/BitSet;set(I)V"),
            remap = false,
            require = 0)
    private void returncapsule$skipNegativeId(BitSet set, int index) {
        if (index >= 0) {
            set.set(index);
        }
    }
}
