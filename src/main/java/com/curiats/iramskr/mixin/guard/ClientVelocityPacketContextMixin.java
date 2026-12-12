package com.curiats.iramskr.mixin.guard;

import com.curiats.iramskr.guard.context.ClientMovementContext;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientVelocityPacketContextMixin {
    @Inject(method = "handleSetEntityMotion", at = @At("HEAD"), require = 0)
    private void iramskr$enterPacketMotion(ClientboundSetEntityMotionPacket packet, CallbackInfo info) {
        ClientMovementContext.enter();
    }

    @Inject(method = "handleSetEntityMotion", at = @At("RETURN"), require = 0)
    private void iramskr$exitPacketMotion(ClientboundSetEntityMotionPacket packet, CallbackInfo info) {
        ClientMovementContext.exit();
    }
}
