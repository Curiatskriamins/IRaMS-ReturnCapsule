package com.curiats.iramskr.mixin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PathFinder.class)
public abstract class PathFinderCycleGuardMixin {
    @Inject(method = "reconstructPath", at = @At("HEAD"), cancellable = true, require = 0)
    private void iramskr$guardCameFromCycle(Node node, BlockPos target, boolean reached,
            CallbackInfoReturnable<Path> cir) {
        List<Node> nodes = new ArrayList<>();
        Set<Node> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        Node current = node;
        while (current != null && seen.add(current)) {
            nodes.add(0, current);
            current = current.cameFrom;
        }
        cir.setReturnValue(new Path(nodes, target, reached));
    }
}
