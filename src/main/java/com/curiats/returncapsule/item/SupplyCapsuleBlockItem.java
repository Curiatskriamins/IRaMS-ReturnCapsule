package com.curiats.returncapsule.item;

import java.util.function.Supplier;

import com.curiats.returncapsule.block.CapsuleStructure;
import com.curiats.returncapsule.registry.ModBlocks;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

public class SupplyCapsuleBlockItem extends BlockItem {
    public SupplyCapsuleBlockItem(Properties properties) {
        this(ModBlocks.CAPSULE, properties);
    }

    public SupplyCapsuleBlockItem(Supplier<? extends Block> block,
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
