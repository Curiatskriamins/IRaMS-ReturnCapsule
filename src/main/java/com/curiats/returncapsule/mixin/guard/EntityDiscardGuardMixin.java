package com.curiats.returncapsule.mixin.guard;
import com.curiats.returncapsule.guard.anchor.AnchorProtectionEvents;
import com.curiats.returncapsule.guard.context.MobDespawnContext;
import com.curiats.returncapsule.guard.conversion.ConversionGuard;
import com.curiats.returncapsule.guard.inventory.BoundLoadoutEvents;


import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.entity.humanoid.NeutralHumanoid;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityDiscardGuardMixin {
    @Inject(method = "setRemoved", at = @At("HEAD"), cancellable = true)
    private void returncapsule$refuseDiscard(Entity.RemovalReason reason, CallbackInfo ci) {
        if (com.curiats.returncapsule.guard.conversion.ConversionGuard.bypassing()
                || com.curiats.returncapsule.guard.context.MobDespawnContext.inside()) {
            return;
        }
        if (((Object) this) instanceof net.minecraft.world.entity.item.ItemEntity item
                && !item.level().isClientSide) {
            net.minecraft.world.item.ItemStack stack = item.getItem();
            boolean anchor = stack.is(com.curiats.returncapsule.registry.ModItems.STANDARD_STORAGE_ANCHOR.get());
            boolean bound = com.curiats.returncapsule.util.BoundLoadout.isBound(stack);
            if ((anchor || bound)
                    && reason != Entity.RemovalReason.UNLOADED_TO_CHUNK
                    && reason != Entity.RemovalReason.UNLOADED_WITH_PLAYER
                    && !stack.isEmpty()
                    && (reason == Entity.RemovalReason.KILLED || item.isInLava() || item.isOnFire()
                        || item.getY() < item.level().getMinBuildHeight() - 4)) {
                boolean rescued = anchor
                        ? com.curiats.returncapsule.guard.anchor.AnchorProtectionEvents.rescue(item)
                        : com.curiats.returncapsule.guard.inventory.BoundLoadoutEvents.rescue(item);
                if (rescued) {
                    ci.cancel();
                }
                return;
            }
        }
        if (!((Object) this instanceof NeutralHumanoid humanoid) || humanoid.level().isClientSide) {
            return;
        }

        ReturnCapsuleMod.LOGGER.debug("[humanoid] removal requested: {} (health {})", reason, humanoid.getHealth());

        boolean nearPlayer = humanoid.level().getNearestPlayer(humanoid, 64.0D) != null;
        boolean refused = nearPlayer
                && (reason == Entity.RemovalReason.DISCARDED
                    || reason == Entity.RemovalReason.UNLOADED_TO_CHUNK);
        if (!refused || humanoid.bypassesProtections()) {
            return;
        }
        if (humanoid.getHealth() <= 0.0F) {
            return;
        }
        ReturnCapsuleMod.LOGGER.debug("[humanoid] refused a discard while at {} health", humanoid.getHealth());
        ci.cancel();
    }
}
