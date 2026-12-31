package com.curiats.iramskr.network;

import java.util.function.Supplier;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.client.BrokenCrystalClientEffect;
import com.curiats.iramskr.client.CounterattackClientState;
import com.curiats.iramskr.client.StigmataTotemAnimation;
import com.curiats.iramskr.entity.MannedCapsuleEntity;
import com.curiats.iramskr.entity.humanoid.HumanoidTraversal;
import com.curiats.iramskr.entity.humanoid.NeutralHumanoid;
import com.curiats.iramskr.event.StigmataEvents;
import com.curiats.iramskr.item.AdvancedDaggerItem;
import com.curiats.iramskr.item.StandardStorageAnchorItem;
import com.curiats.iramskr.util.NewOrderControl;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public final class ModNetwork {
    private static final String VERSION = "7";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            IramskrMod.id("main"), () -> VERSION, VERSION::equals, VERSION::equals);

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, OpenTransportMenuMessage.class,
                OpenTransportMenuMessage::encode, OpenTransportMenuMessage::decode,
                OpenTransportMenuMessage::handle);
        CHANNEL.registerMessage(id++, RagdollEndMessage.class,
                RagdollEndMessage::encode, RagdollEndMessage::decode, RagdollEndMessage::handle);
        CHANNEL.registerMessage(id++, RagdollStartMessage.class,
                RagdollStartMessage::encode, RagdollStartMessage::decode, RagdollStartMessage::handle);
        CHANNEL.registerMessage(id++, ToggleAnchorGuardMessage.class,
                ToggleAnchorGuardMessage::encode, ToggleAnchorGuardMessage::decode,
                ToggleAnchorGuardMessage::handle);
        CHANNEL.registerMessage(id++, SwitchDaggerModeMessage.class,
                SwitchDaggerModeMessage::encode, SwitchDaggerModeMessage::decode,
                SwitchDaggerModeMessage::handle);
        CHANNEL.registerMessage(id++, ControlInputMessage.class,
                ControlInputMessage::encode, ControlInputMessage::decode,
                ControlInputMessage::handle);
        CHANNEL.registerMessage(id++, StigmataHatredMessage.class,
                StigmataHatredMessage::encode, StigmataHatredMessage::decode,
                StigmataHatredMessage::handle);
        CHANNEL.registerMessage(id++, StigmataTotemMessage.class,
                StigmataTotemMessage::encode, StigmataTotemMessage::decode,
                StigmataTotemMessage::handle);
        CHANNEL.registerMessage(id++, BrokenCrystalInvertMessage.class,
                BrokenCrystalInvertMessage::encode, BrokenCrystalInvertMessage::decode,
                BrokenCrystalInvertMessage::handle);
        CHANNEL.registerMessage(id++, CounterattackStateMessage.class,
                CounterattackStateMessage::encode, CounterattackStateMessage::decode,
                CounterattackStateMessage::handle);
    }

    public static void sendControlInput(int entityId, float forward, float strafe, boolean jump) {
        CHANNEL.sendToServer(new ControlInputMessage(entityId, forward, strafe, jump));
    }

    public static void openTransportMenu(int entityId) {
        CHANNEL.sendToServer(new OpenTransportMenuMessage(entityId));
    }

    public static void toggleAnchorGuard(int slot) {
        CHANNEL.sendToServer(new ToggleAnchorGuardMessage(slot, false));
    }

    public static void toggleItemAbility(int inventorySlot) {
        CHANNEL.sendToServer(new ToggleAnchorGuardMessage(inventorySlot, true));
    }

    public static void syncStigmataHatred(ServerPlayer player, int hatred) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new StigmataHatredMessage(hatred));
    }

    public static void playStigmataTotem(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new StigmataTotemMessage());
    }

    public static void invertBrokenCrystalTooltip(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new BrokenCrystalInvertMessage());
    }

    public static void sendCounterattackState(ServerPlayer player, boolean active) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new CounterattackStateMessage(active));
    }

    public static void switchDaggerMode(int inventorySlot) {
        CHANNEL.sendToServer(new SwitchDaggerModeMessage(inventorySlot, true));
    }

    public static void switchDaggerModeFromMenu(int slot) {
        CHANNEL.sendToServer(new SwitchDaggerModeMessage(slot, false));
    }

    public static void sendRagdollStart(int entityId) {
        CHANNEL.sendToServer(new RagdollStartMessage(entityId));
    }

    public static void sendRagdollEnd(int entityId, Vec3 position) {
        CHANNEL.sendToServer(new RagdollEndMessage(entityId, position.x, position.y, position.z));
    }

    public record ToggleAnchorGuardMessage(int slot, boolean inventory) {
        public static void encode(ToggleAnchorGuardMessage message, FriendlyByteBuf buffer) {
            buffer.writeVarInt(message.slot);
            buffer.writeBoolean(message.inventory);
        }

        public static ToggleAnchorGuardMessage decode(FriendlyByteBuf buffer) {
            return new ToggleAnchorGuardMessage(buffer.readVarInt(), buffer.readBoolean());
        }

        public static void handle(ToggleAnchorGuardMessage message,
                                  Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player == null) {
                    return;
                }
                ItemStack stack;
                if (message.inventory) {
                    if (message.slot < 0 || message.slot >= 41) {
                        return;
                    }
                    stack = player.getInventory().getItem(message.slot);
                } else {
                    if (message.slot < 0 || message.slot >= player.containerMenu.slots.size()) {
                        return;
                    }
                    stack = player.containerMenu.getSlot(message.slot).getItem();
                }
                if (stack.getItem() instanceof StandardStorageAnchorItem) {
                    StandardStorageAnchorItem.toggleGuard(stack);
                } else if (stack.getItem() instanceof AdvancedDaggerItem) {
                    if (AdvancedDaggerItem.corrosionMode(stack)) {
                        player.displayClientMessage(Component.translatable(
                                "message.iramskr.dagger_aura_locked"), true);
                        return;
                    }
                    AdvancedDaggerItem.toggleAura(stack);
                } else {
                    return;
                }
                if (!message.inventory && message.slot < player.containerMenu.slots.size()) {
                    player.containerMenu.getSlot(message.slot).setChanged();
                }
                player.containerMenu.broadcastChanges();
                player.inventoryMenu.broadcastChanges();
            });
            context.setPacketHandled(true);
        }
    }

    public record SwitchDaggerModeMessage(int slot, boolean inventory) {
        public static void encode(SwitchDaggerModeMessage message, FriendlyByteBuf buffer) {
            buffer.writeVarInt(message.slot);
            buffer.writeBoolean(message.inventory);
        }

        public static SwitchDaggerModeMessage decode(FriendlyByteBuf buffer) {
            return new SwitchDaggerModeMessage(buffer.readVarInt(), buffer.readBoolean());
        }

        public static void handle(SwitchDaggerModeMessage message,
                                  Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player == null) {
                    return;
                }
                ItemStack stack;
                if (message.inventory) {
                    if (message.slot < 0 || message.slot >= 41) {
                        return;
                    }
                    stack = player.getInventory().getItem(message.slot);
                } else {
                    if (message.slot < 0 || message.slot >= player.containerMenu.slots.size()) {
                        return;
                    }
                    stack = player.containerMenu.getSlot(message.slot).getItem();
                }
                if (!(stack.getItem() instanceof AdvancedDaggerItem)) {
                    return;
                }
                AdvancedDaggerItem.switchMode(stack);
                boolean corrosion = AdvancedDaggerItem.corrosionMode(stack);
                player.displayClientMessage(Component.translatable(corrosion
                        ? "message.iramskr.dagger_mode_corrosion"
                        : "message.iramskr.dagger_mode_normal"), true);
                if (!message.inventory && message.slot < player.containerMenu.slots.size()) {
                    player.containerMenu.getSlot(message.slot).setChanged();
                }
                player.containerMenu.broadcastChanges();
                player.inventoryMenu.broadcastChanges();
            });
            context.setPacketHandled(true);
        }
    }

    public record ControlInputMessage(int entityId, float forward, float strafe, boolean jump) {
        public static void encode(ControlInputMessage message, FriendlyByteBuf buffer) {
            buffer.writeVarInt(message.entityId);
            buffer.writeFloat(message.forward);
            buffer.writeFloat(message.strafe);
            buffer.writeBoolean(message.jump);
        }

        public static ControlInputMessage decode(FriendlyByteBuf buffer) {
            return new ControlInputMessage(buffer.readVarInt(), buffer.readFloat(),
                    buffer.readFloat(), buffer.readBoolean());
        }

        public static void handle(ControlInputMessage message,
                                  Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null) {
                    NewOrderControl.onInput(
                            player, message.entityId, message.forward, message.strafe, message.jump);
                }
            });
            context.setPacketHandled(true);
        }
    }

    public record OpenTransportMenuMessage(int entityId) {
        public static void encode(OpenTransportMenuMessage message, FriendlyByteBuf buffer) {
            buffer.writeVarInt(message.entityId);
        }

        public static OpenTransportMenuMessage decode(FriendlyByteBuf buffer) {
            return new OpenTransportMenuMessage(buffer.readVarInt());
        }

        public static void handle(OpenTransportMenuMessage message,
                                  Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null && player.level().getEntity(message.entityId) instanceof MannedCapsuleEntity capsule
                        && (capsule.hasPassenger(player) || player.distanceToSqr(capsule) < 64.0D)) {
                    player.openMenu(capsule);
                }
            });
            context.setPacketHandled(true);
        }
    }

    public record StigmataHatredMessage(int hatred) {
        public static void encode(StigmataHatredMessage message, FriendlyByteBuf buffer) {
            buffer.writeVarInt(message.hatred);
        }

        public static StigmataHatredMessage decode(FriendlyByteBuf buffer) {
            return new StigmataHatredMessage(buffer.readVarInt());
        }

        public static void handle(StigmataHatredMessage message,
                                  Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> StigmataEvents.setClientHatred(message.hatred));
            context.setPacketHandled(true);
        }
    }

    public record StigmataTotemMessage() {
        public static void encode(StigmataTotemMessage message, FriendlyByteBuf buffer) {
        }

        public static StigmataTotemMessage decode(FriendlyByteBuf buffer) {
            return new StigmataTotemMessage();
        }

        public static void handle(StigmataTotemMessage message,
                                  Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(
                    Dist.CLIENT, () -> StigmataTotemAnimation::play));
            context.setPacketHandled(true);
        }
    }

    public record BrokenCrystalInvertMessage() {
        public static void encode(BrokenCrystalInvertMessage message, FriendlyByteBuf buffer) {
        }

        public static BrokenCrystalInvertMessage decode(FriendlyByteBuf buffer) {
            return new BrokenCrystalInvertMessage();
        }

        public static void handle(BrokenCrystalInvertMessage message,
                                  Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(
                    Dist.CLIENT, () -> BrokenCrystalClientEffect::invert));
            context.setPacketHandled(true);
        }
    }

    public record CounterattackStateMessage(boolean active) {
        public static void encode(CounterattackStateMessage message, FriendlyByteBuf buffer) {
            buffer.writeBoolean(message.active);
        }

        public static CounterattackStateMessage decode(FriendlyByteBuf buffer) {
            return new CounterattackStateMessage(buffer.readBoolean());
        }

        public static void handle(CounterattackStateMessage message,
                                  Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(
                    Dist.CLIENT, () -> () -> CounterattackClientState.setActive(message.active)));
            context.setPacketHandled(true);
        }
    }

    private static BlockPos findLanding(ServerPlayer player,
                                                          NeutralHumanoid humanoid,
                                                          Vec3 target) {
        BlockPos origin = BlockPos.containing(target.x, target.y, target.z);
        Level level = player.level();
        if (HumanoidTraversal.canStandOn(level, origin)) {
            return origin;
        }
        for (int dy = 1; dy <= 3; dy++) {
            BlockPos up = origin.above(dy);
            if (HumanoidTraversal.canStandOn(level, up)) {
                return up;
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos side = origin.offset(dx, 0, dz);
                if (HumanoidTraversal.canStandOn(level, side)) {
                    return side;
                }
            }
        }
        return humanoid.blockPosition();
    }

    public record RagdollEndMessage(int entityId, double x, double y, double z) {
        public static void encode(RagdollEndMessage message, FriendlyByteBuf buffer) {
            buffer.writeVarInt(message.entityId);
            buffer.writeDouble(message.x);
            buffer.writeDouble(message.y);
            buffer.writeDouble(message.z);
        }

        public static RagdollEndMessage decode(FriendlyByteBuf buffer) {
            return new RagdollEndMessage(buffer.readVarInt(), buffer.readDouble(),
                    buffer.readDouble(), buffer.readDouble());
        }

        public static void handle(RagdollEndMessage message,
                                  Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player == null) {
                    return;
                }
                if (player.level().getEntity(message.entityId)
                        instanceof NeutralHumanoid humanoid) {
                    Vec3 target = new Vec3(message.x, message.y, message.z);
                    if (humanoid.position().distanceToSqr(target) < 1024.0D) {
                        BlockPos landing = findLanding(player, humanoid, target);
                        humanoid.moveTo(landing.getX() + 0.5D, landing.getY(), landing.getZ() + 0.5D,
                                humanoid.getYRot(), humanoid.getXRot());
                        humanoid.setDeltaMovement(Vec3.ZERO);
                        humanoid.hasImpulse = false;
                    }
                }
            });
            context.setPacketHandled(true);
        }
    }

    public record RagdollStartMessage(int entityId) {
        public static void encode(RagdollStartMessage message, FriendlyByteBuf buffer) {
            buffer.writeVarInt(message.entityId);
        }

        public static RagdollStartMessage decode(FriendlyByteBuf buffer) {
            return new RagdollStartMessage(buffer.readVarInt());
        }

        public static void handle(RagdollStartMessage message,
                                  Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player == null) {
                    return;
                }
                if (player.level().getEntity(message.entityId)
                        instanceof NeutralHumanoid humanoid
                        && player.distanceToSqr(humanoid) < 4096.0D) {
                    humanoid.knockDownServer(100);
                }
            });
            context.setPacketHandled(true);
        }
    }

    private ModNetwork() {
    }
}
