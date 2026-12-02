package com.curiats.returncapsule.mixin.guard;
import com.curiats.returncapsule.guard.context.ServerHurtContext;
import com.curiats.returncapsule.guard.context.ServerPacketContext;
import com.curiats.returncapsule.guard.context.ServerPlayerTickContext;
import com.curiats.returncapsule.guard.context.TickingContext;
import com.curiats.returncapsule.guard.position.AnchorTeleportGuard;
import com.curiats.returncapsule.guard.position.ForcedDisplacementGuard;


import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.entity.humanoid.NeutralHumanoid;
import com.curiats.returncapsule.guard.position.AnchorTeleportGuard;
import com.curiats.returncapsule.guard.position.ForcedDisplacementGuard;
import com.curiats.returncapsule.guard.context.ServerHurtContext;
import com.curiats.returncapsule.guard.context.ServerPacketContext;
import com.curiats.returncapsule.guard.context.ServerPlayerTickContext;
import com.curiats.returncapsule.guard.context.TickingContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class PlayerPositionGuardMixin {
    @Inject(method = "setPosRaw(DDD)V", at = @At("HEAD"), cancellable = true, require = 1)
    private void returncapsule$guardPosition(double x, double y, double z, CallbackInfo info) {
        if (!((Object) this instanceof ServerPlayer player)) {
            return;
        }

        if (player.level() == null || player.level().isClientSide || player.tickCount < 20) {
            return;
        }
        try {
            if (player.isSpectator() || player.isPassenger() || player.isChangingDimension()) {
                return;
            }
            if (ServerPlayerTickContext.inside() || ServerPacketContext.inside() || ServerHurtContext.inside()
                    || AnchorTeleportGuard.isExempt(player)) {
                return;
            }
            if (!ForcedDisplacementGuard.hasGuard(player)) {
                return;
            }
            Entity actor = TickingContext.current();

            if (actor == null || actor == player || isPlayerOwned(actor, player)) {
                return;
            }

            if (actor instanceof Projectile) {
                info.cancel();
                return;
            }
            if (!(actor instanceof LivingEntity) || actor instanceof Player
                    || actor instanceof NeutralHumanoid) {
                return;
            }
        } catch (Throwable ignored) {
            return;
        }
        info.cancel();
        if (com.curiats.returncapsule.Config.anchorGuardDebug()) {
            Entity actor = TickingContext.current();
            ReturnCapsuleMod.LOGGER.info("[guard] blocked position write for {} to {}, {}, {} (actor {})",
                    player.getGameProfile() == null ? "?" : player.getGameProfile().getName(), x, y, z,
                    actor == null ? "null" : actor.getType());
        }
    }

    private static boolean isPlayerOwned(Entity actor, ServerPlayer player) {
        if (actor instanceof Projectile projectile && projectile.getOwner() == player) {
            return true;
        }
        if (actor instanceof OwnableEntity ownable && player.getUUID().equals(ownable.getOwnerUUID())) {
            return true;
        }
        if (actor.getControllingPassenger() == player) {
            return true;
        }
        for (Entity passenger : actor.getPassengers()) {
            if (passenger == player) {
                return true;
            }
        }
        return actor.getVehicle() == player;
    }
}
