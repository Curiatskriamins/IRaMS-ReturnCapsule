package com.curiats.returncapsule.mixin;

import com.curiats.returncapsule.event.AnchorFieldProtection;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Blocks destroyed by mobs inside an anchor field never spit their loot on the ground. */
@Mixin(Block.class)
public abstract class BlockDropGuardMixin {

    @Inject(method = "popResource(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("HEAD"), cancellable = true, require = 1)
    private static void returncapsule$guardPopResource(Level level, BlockPos pos, ItemStack stack, CallbackInfo info) {
        if (AnchorFieldProtection.shouldSuppressDrop(level, pos)) {
            info.cancel();
        }
    }

    @Inject(method = "popResourceFromFace(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void returncapsule$guardPopResourceFromFace(Level level, BlockPos pos,
                                                               net.minecraft.core.Direction direction, ItemStack stack,
                                                               CallbackInfo info) {
        if (AnchorFieldProtection.shouldSuppressDrop(level, pos)) {
            info.cancel();
        }
    }
}
