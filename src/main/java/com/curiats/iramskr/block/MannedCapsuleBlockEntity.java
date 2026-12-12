package com.curiats.iramskr.block;

import com.curiats.iramskr.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.network.chat.Component;

public class MannedCapsuleBlockEntity extends SupplyCapsuleBlockEntity {
    public MannedCapsuleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MANNED_CAPSULE.get(), pos, state, true);
    }

    @Override
    public Component getName() {
        return Component.translatable("block.iramskr.manned_capsule");
    }

    @Override
    public Component getDisplayName() {
        return this.getName();
    }
}
