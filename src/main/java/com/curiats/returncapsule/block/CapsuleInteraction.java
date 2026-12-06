package com.curiats.returncapsule.block;

import com.curiats.returncapsule.registry.ModSounds;
import com.curiats.returncapsule.util.BoundLoadout;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

public final class CapsuleInteraction {
    public static InteractionResult use(Level level, BlockPos pos, Player player,
                                        InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SupplyCapsuleBlockEntity capsule)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        if (capsule.manned()) {
            return openManned(capsule, player);
        }
        if (player.isShiftKeyDown()) {
            SupplyCapsuleBlockEntity.AnimState state = capsule.getAnimState();
            if (state == SupplyCapsuleBlockEntity.AnimState.OPEN || state == SupplyCapsuleBlockEntity.AnimState.OPENING) {
                capsule.startClosing();
                return InteractionResult.CONSUME;
            }
            return InteractionResult.PASS;
        }
        switch (capsule.getAnimState()) {
            case CLOSED -> {
                if (capsule.claimPressureSound()) {
                    level.playSound(null, pos, ModSounds.CAPSULE_OPEN.get(),
                            SoundSource.BLOCKS, 1.0F, 1.0F);
                }
                capsule.startOpening();
            }
            case OPEN -> {
                grantKit(capsule, player);
                player.openMenu(capsule);
            }
            case OPENING, CLOSING -> {
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.CONSUME;
    }

    private static InteractionResult openManned(SupplyCapsuleBlockEntity capsule, Player player) {
        if (grantKit(capsule, player) == InteractionResult.CONSUME) {
            return InteractionResult.CONSUME;
        }
        player.openMenu(capsule);
        return InteractionResult.CONSUME;
    }

    private static InteractionResult grantKit(SupplyCapsuleBlockEntity capsule, Player player) {
        if (capsule.kitOwner() == null) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer server)
                || !server.getUUID().equals(capsule.kitOwner())) {
            player.displayClientMessage(Component.translatable(
                    "message.returncapsule.kit_owner_only"), true);
            return InteractionResult.CONSUME;
        }
        if (BoundLoadout.isGranted(server)) {
            capsule.setKitOwner(null);
        } else if (BoundLoadout.fillCapsule(capsule, server)) {
            capsule.setKitOwner(null);
        }
        return InteractionResult.SUCCESS;
    }

    private CapsuleInteraction() {
    }
}
