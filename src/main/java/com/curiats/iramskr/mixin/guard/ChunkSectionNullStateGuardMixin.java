package com.curiats.iramskr.mixin.guard;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunkSection.class)
public class ChunkSectionNullStateGuardMixin {
    @Inject(method = "getBlockState", at = @At("RETURN"), cancellable = true, require = 0)
    private void iramskr$airForNullState(int x, int y, int z, CallbackInfoReturnable<BlockState> info) {
        if (info.getReturnValue() == null) {
            info.setReturnValue(Blocks.AIR.defaultBlockState());
        }
    }
}
