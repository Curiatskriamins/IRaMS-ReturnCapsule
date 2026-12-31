package com.curiats.iramskr.mixin.guard;

import java.util.concurrent.atomic.AtomicBoolean;

import com.curiats.iramskr.IramskrMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkSerializer.class)
public class ChunkInvalidBlockStateSanitizerMixin {
    private static final AtomicBoolean REPORTED = new AtomicBoolean();

    @Inject(method = "write", at = @At("HEAD"))
    private static void iramskr$sanitizeBlockStates(ServerLevel level, ChunkAccess chunk,
                                                     CallbackInfoReturnable<CompoundTag> info) {
        LevelChunkSection[] sections = chunk.getSections();
        if (sections == null) {
            return;
        }
        int replaced = 0;
        for (int index = 0; index < sections.length; index++) {
            LevelChunkSection section = sections[index];
            if (section == null || !section.maybeHas(state -> !iramskr$isRegistered(state))) {
                continue;
            }
            PalettedContainer<BlockState> original = section.getStates();
            PalettedContainer<BlockState> clean = new PalettedContainer<>(
                    Block.BLOCK_STATE_REGISTRY, Blocks.AIR.defaultBlockState(),
                    PalettedContainer.Strategy.SECTION_STATES);
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        BlockState state = original.get(x, y, z);
                        if (!iramskr$isRegistered(state)) {
                            state = Blocks.AIR.defaultBlockState();
                            replaced++;
                        }
                        clean.set(x, y, z, state);
                    }
                }
            }
            sections[index] = new LevelChunkSection(clean, section.getBiomes());
        }
        if (replaced > 0 && REPORTED.compareAndSet(false, true)) {
            IramskrMod.LOGGER.warn("[compat] Replaced {} unregistered block state(s) with air while saving",
                    replaced);
        }
    }

    private static boolean iramskr$isRegistered(BlockState state) {
        if (state == null) {
            return false;
        }
        Block block = state.getBlock();
        return block != null && BuiltInRegistries.BLOCK.getKey(block) != null;
    }
}
