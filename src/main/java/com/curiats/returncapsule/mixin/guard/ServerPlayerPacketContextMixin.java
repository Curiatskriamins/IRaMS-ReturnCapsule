package com.curiats.returncapsule.mixin.guard;
import com.curiats.returncapsule.guard.context.ServerPacketContext;


import com.curiats.returncapsule.guard.context.ServerPacketContext;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerPlayerPacketContextMixin {
    @Inject(method = "handleMovePlayer", at = @At("HEAD"))
    private void e1(ServerboundMovePlayerPacket packet, CallbackInfo info) { ServerPacketContext.enter(); }

    @Inject(method = "handleMovePlayer", at = @At("RETURN"))
    private void x1(ServerboundMovePlayerPacket packet, CallbackInfo info) { ServerPacketContext.exit(); }

    @Inject(method = "handlePlayerAction", at = @At("HEAD"))
    private void e2(ServerboundPlayerActionPacket packet, CallbackInfo info) { ServerPacketContext.enter(); }

    @Inject(method = "handlePlayerAction", at = @At("RETURN"))
    private void x2(ServerboundPlayerActionPacket packet, CallbackInfo info) { ServerPacketContext.exit(); }

    @Inject(method = "handleUseItemOn", at = @At("HEAD"))
    private void e3(ServerboundUseItemOnPacket packet, CallbackInfo info) { ServerPacketContext.enter(); }

    @Inject(method = "handleUseItemOn", at = @At("RETURN"))
    private void x3(ServerboundUseItemOnPacket packet, CallbackInfo info) { ServerPacketContext.exit(); }

    @Inject(method = "handleUseItem", at = @At("HEAD"))
    private void e4(ServerboundUseItemPacket packet, CallbackInfo info) { ServerPacketContext.enter(); }

    @Inject(method = "handleUseItem", at = @At("RETURN"))
    private void x4(ServerboundUseItemPacket packet, CallbackInfo info) { ServerPacketContext.exit(); }

    @Inject(method = "handleInteract", at = @At("HEAD"))
    private void e5(ServerboundInteractPacket packet, CallbackInfo info) { ServerPacketContext.enter(); }

    @Inject(method = "handleInteract", at = @At("RETURN"))
    private void x5(ServerboundInteractPacket packet, CallbackInfo info) { ServerPacketContext.exit(); }

    @Inject(method = "handleAcceptTeleportPacket", at = @At("HEAD"))
    private void e6(ServerboundAcceptTeleportationPacket packet, CallbackInfo info) { ServerPacketContext.enter(); }

    @Inject(method = "handleAcceptTeleportPacket", at = @At("RETURN"))
    private void x6(ServerboundAcceptTeleportationPacket packet, CallbackInfo info) { ServerPacketContext.exit(); }

    @Inject(method = "handlePlayerCommand", at = @At("HEAD"))
    private void e7(ServerboundPlayerCommandPacket packet, CallbackInfo info) { ServerPacketContext.enter(); }

    @Inject(method = "handlePlayerCommand", at = @At("RETURN"))
    private void x7(ServerboundPlayerCommandPacket packet, CallbackInfo info) { ServerPacketContext.exit(); }

    @Inject(method = "handleClientCommand", at = @At("HEAD"))
    private void e8(ServerboundClientCommandPacket packet, CallbackInfo info) { ServerPacketContext.enter(); }

    @Inject(method = "handleClientCommand", at = @At("RETURN"))
    private void x8(ServerboundClientCommandPacket packet, CallbackInfo info) { ServerPacketContext.exit(); }

    @Inject(method = "handleCustomPayload", at = @At("HEAD"))
    private void e9(ServerboundCustomPayloadPacket packet, CallbackInfo info) { ServerPacketContext.enter(); }

    @Inject(method = "handleCustomPayload", at = @At("RETURN"))
    private void x9(ServerboundCustomPayloadPacket packet, CallbackInfo info) { ServerPacketContext.exit(); }
}
