package com.curiats.returncapsule.block;

import com.curiats.returncapsule.Config;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;

final class CapsuleAnimator {
    private static final String TAG_STATE = "AnimState";
    private static final String TAG_START = "AnimStart";

    private final SupplyCapsuleBlockEntity owner;
    private SupplyCapsuleBlockEntity.AnimState state = SupplyCapsuleBlockEntity.AnimState.CLOSED;
    private long startTick;

    CapsuleAnimator(SupplyCapsuleBlockEntity owner) {
        this.owner = owner;
    }

    SupplyCapsuleBlockEntity.AnimState state() {
        return this.state;
    }

    void open() {
        if (this.owner.getLevel() == null || this.owner.getLevel().isClientSide
                || this.state != SupplyCapsuleBlockEntity.AnimState.CLOSED) {
            return;
        }
        this.state = SupplyCapsuleBlockEntity.AnimState.OPENING;
        this.startTick = this.owner.getLevel().getGameTime();
        this.sync();
    }

    void close() {
        if (this.owner.getLevel() == null || this.owner.getLevel().isClientSide
                || this.state == SupplyCapsuleBlockEntity.AnimState.CLOSED
                || this.state == SupplyCapsuleBlockEntity.AnimState.CLOSING) {
            return;
        }
        this.state = SupplyCapsuleBlockEntity.AnimState.CLOSING;
        this.startTick = this.owner.getLevel().getGameTime();
        this.sync();
    }

    void tick(ServerLevel level) {
        long elapsed = level.getGameTime() - this.startTick;
        if (this.state == SupplyCapsuleBlockEntity.AnimState.OPENING
                && elapsed >= Config.CAPSULE_OPEN_TICKS.get()) {
            this.state = SupplyCapsuleBlockEntity.AnimState.OPEN;
            this.sync();
        } else if (this.state == SupplyCapsuleBlockEntity.AnimState.CLOSING
                && elapsed >= Config.CAPSULE_CLOSE_TICKS.get()) {
            this.state = SupplyCapsuleBlockEntity.AnimState.CLOSED;
            this.sync();
        }
    }

    float lidProgress(float partialTick) {
        long elapsed = this.owner.getLevel() == null ? 0L
                : this.owner.getLevel().getGameTime() - this.startTick;
        float smoothElapsed = elapsed + partialTick;
        return switch (this.state) {
            case OPENING -> easeInSine(Mth.clamp(smoothElapsed / (float) Config.LID_OPEN_TICKS.get(), 0.0F, 1.0F));
            case OPEN -> 1.0F;
            case CLOSING -> 1.0F - easeInSine(Mth.clamp(smoothElapsed / (float) Config.LID_CLOSE_TICKS.get(), 0.0F, 1.0F));
            case CLOSED -> 0.0F;
        };
    }

    /**
     * The ease the lid animation was authored with in Blockbench ({@code easeInSine}), evaluated here because the
     * animation file is not played at runtime: the lid is moved from this progress value directly.
     */
    private static float easeInSine(float t) {
        return 1.0F - Mth.cos(t * (float) Math.PI * 0.5F);
    }

    void sync() {
        this.owner.syncToClients();
    }

    void save(CompoundTag tag) {
        tag.putString(TAG_STATE, this.state.name());
        tag.putLong(TAG_START, this.startTick);
    }

    void load(CompoundTag tag) {
        this.state = readState(tag);
        this.startTick = tag.getLong(TAG_START);
    }

    CompoundTag writeSyncTag() {
        CompoundTag tag = new CompoundTag();
        this.save(tag);
        return tag;
    }

    void readSyncTag(CompoundTag tag) {
        this.load(tag);
    }

    private static SupplyCapsuleBlockEntity.AnimState readState(CompoundTag tag) {
        if (!tag.contains(TAG_STATE)) {
            return SupplyCapsuleBlockEntity.AnimState.CLOSED;
        }
        try {
            return SupplyCapsuleBlockEntity.AnimState.valueOf(tag.getString(TAG_STATE));
        } catch (IllegalArgumentException exception) {
            return SupplyCapsuleBlockEntity.AnimState.CLOSED;
        }
    }
}
