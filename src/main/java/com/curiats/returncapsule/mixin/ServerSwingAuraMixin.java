package com.curiats.returncapsule.mixin;

import com.curiats.returncapsule.event.DaggerCombatEvents;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerSwingAuraMixin {

    @Shadow
    public ServerPlayer player;

    @Inject(method = "handleAnimate", at = @At("TAIL"), require = 0)
    private void returncapsule$auraSweep(ServerboundSwingPacket packet, CallbackInfo info) {
        if (this.player != null && !this.player.level().isClientSide) {
            DaggerCombatEvents.onSwing(this.player);
        }
    }
}
