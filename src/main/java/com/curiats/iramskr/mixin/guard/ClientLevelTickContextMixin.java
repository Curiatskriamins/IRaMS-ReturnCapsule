package com.curiats.iramskr.mixin.guard;

import com.curiats.iramskr.guard.context.TickingContext;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public abstract class ClientLevelTickContextMixin {
    @Inject(method = "tickNonPassenger", at = @At("HEAD"), require = 1)
    private void iramskr$enterContext(Entity entity, CallbackInfo info) {
        TickingContext.enter(entity);
    }

    @Inject(method = "tickNonPassenger", at = @At("RETURN"), require = 1)
    private void iramskr$exitContext(Entity entity, CallbackInfo info) {
        TickingContext.exit();
    }

    @Inject(method = "tickPassenger", at = @At("HEAD"), require = 1)
    private void iramskr$enterPassengerContext(Entity vehicle, Entity passenger, CallbackInfo info) {
        TickingContext.enter(vehicle);
        TickingContext.enter(passenger);
    }

    @Inject(method = "tickPassenger", at = @At("RETURN"), require = 1)
    private void iramskr$exitPassengerContext(Entity vehicle, Entity passenger, CallbackInfo info) {
        TickingContext.exit();
        TickingContext.exit();
    }
}
