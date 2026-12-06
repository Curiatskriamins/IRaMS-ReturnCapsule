package com.curiats.returncapsule.mixin.guard;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.entity.humanoid.NeutralHumanoid;
import com.curiats.returncapsule.guard.anchor.AnchorProtectionEvents;
import com.curiats.returncapsule.guard.context.MobDespawnContext;
import com.curiats.returncapsule.guard.conversion.ConversionGuard;
import com.curiats.returncapsule.guard.inventory.BoundLoadoutEvents;
import com.curiats.returncapsule.registry.ModItems;
import com.curiats.returncapsule.util.BoundLoadout;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityDiscardGuardMixin {
    private static final double PLAYER_SEARCH_RADIUS = 64.0D;
    @Inject(method = "setRemoved", at = @At("HEAD"), cancellable = true)
    private void returncapsule$refuseDiscard(Entity.RemovalReason reason, CallbackInfo ci) {
        if (ConversionGuard.bypassing()
                || MobDespawnContext.inside()) {
            return;
        }
        if (((Object) this) instanceof ItemEntity item
                && !item.level().isClientSide) {
            ItemStack stack = item.getItem();
            boolean anchor = stack.is(ModItems.STANDARD_STORAGE_ANCHOR.get());
            boolean bound = BoundLoadout.isBound(stack);
            if ((anchor || bound)
                    && reason != Entity.RemovalReason.UNLOADED_TO_CHUNK
                    && reason != Entity.RemovalReason.UNLOADED_WITH_PLAYER
                    && !stack.isEmpty()
                    && (reason == Entity.RemovalReason.KILLED || item.isInLava() || item.isOnFire()
                        || item.getY() < item.level().getMinBuildHeight() - 4)) {
                boolean rescued = anchor
                        ? AnchorProtectionEvents.rescue(item)
                        : BoundLoadoutEvents.rescue(item);
                if (rescued) {
                    ci.cancel();
                }
                return;
            }
        }
        if (!((Object) this instanceof NeutralHumanoid humanoid) || humanoid.level().isClientSide) {
            return;
        }

        boolean nearPlayer = humanoid.level().getNearestPlayer(humanoid, PLAYER_SEARCH_RADIUS) != null;
        boolean refused = nearPlayer
                && (reason == Entity.RemovalReason.DISCARDED
                    || reason == Entity.RemovalReason.UNLOADED_TO_CHUNK);
        if (!refused || humanoid.bypassesProtections()) {
            return;
        }
        if (humanoid.getHealth() <= 0.0F) {
            return;
        }
        ci.cancel();
    }
}
