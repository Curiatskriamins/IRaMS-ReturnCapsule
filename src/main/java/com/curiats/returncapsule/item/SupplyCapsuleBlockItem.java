package com.curiats.returncapsule.item;

import com.curiats.returncapsule.block.CapsuleStructure;
import com.curiats.returncapsule.registry.ModBlocks;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.UseOnContext;

public class SupplyCapsuleBlockItem extends BlockItem {
    public SupplyCapsuleBlockItem(Properties properties) {
        this(ModBlocks.CAPSULE, properties);
    }

    public SupplyCapsuleBlockItem(java.util.function.Supplier<? extends net.minecraft.world.level.block.Block> block,
                            Properties properties) {
        super(block.get(), properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (CapsuleStructure.isCapsuleStructure(context.getLevel(), context.getClickedPos())) {
            return InteractionResult.PASS;
        }
        return super.useOn(context);
    }
}
