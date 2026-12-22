package com.curiats.iramskr.block;

import com.curiats.iramskr.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class GlowBlockEntity extends BlockEntity {
    public GlowBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GLOW.get(), pos, state);
    }
}
