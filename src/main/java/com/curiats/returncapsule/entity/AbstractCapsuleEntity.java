package com.curiats.returncapsule.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.curiats.returncapsule.Config;
import com.curiats.returncapsule.compat.ShockManager;
import com.curiats.returncapsule.entity.fall.CapsuleKind;
import com.curiats.returncapsule.entity.fall.ShakeBurst;
import com.curiats.returncapsule.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public abstract class AbstractCapsuleEntity extends FallingCapsuleEntity {
    private static final TicketType<BlockPos> FALL_TICKET = TicketType.create("returncapsule_fall", BlockPos::compareTo);

    protected final CapsuleInventory inventory;

    @Nullable
    private BlockPos fallTarget;

    protected AbstractCapsuleEntity(EntityType<?> type, Level level) {
        super(type, level);
        int slots = capsuleKind().slots() > 0 ? capsuleKind().slots() : Config.containerSlots();
        this.inventory = new CapsuleInventory(slots, player -> player.distanceToSqr(this) < 64.0D);
    }

    public abstract CapsuleKind capsuleKind();

    public CapsuleInventory inventory() {
        return this.inventory;
    }

    @Override
    protected final void onLanded(ServerLevel server) {
        if (this.impacted || this.anchor == null) {
            return;
        }
        this.impacted = true;
        this.anchor = resolveLanding(server);
        if (this.anchor == null) {
            this.discard();
            return;
        }
        BlockPos landing = this.anchor;
        this.releaseFallTarget(server);
        this.keepLoaded(server, landing);
        Vec3 center = new Vec3(landing.getX() + 0.5D, landing.getY() + 1.0D, landing.getZ() + 0.5D);
        this.impactEffects(server, landing);
        Set<UUID> excluded = this.shockExclusions(server);
        this.beforeShock(server, landing);
        if (capsuleKind().trueDamage()) {
            ShockManager.impact(server, center, Config.IMPACT_HALF_SIZE.get(), this, excluded);
        }
        this.afterShock(server, landing);
        this.afterImpact(server, landing);
        this.placeCargo(server, landing);
        this.discard();
    }

    private void keepLoaded(ServerLevel server, BlockPos landing) {
        int radius = capsuleKind().radius();
        int minX = (landing.getX() - radius) >> 4;
        int maxX = (landing.getX() + radius) >> 4;
        int minZ = (landing.getZ() - radius) >> 4;
        int maxZ = (landing.getZ() + radius) >> 4;
        List<ChunkPos> chunks = new ArrayList<>(4);
        for (int cx = minX; cx <= maxX; cx++) {
            for (int cz = minZ; cz <= maxZ; cz++) {
                ChunkPos chunk = new ChunkPos(cx, cz);
                chunks.add(chunk);
                server.getChunkSource().addRegionTicket(TicketType.PORTAL, chunk, 2, landing);
                server.getChunk(cx, cz);
            }
        }
        server.getServer().tell(new TickTask(200, () -> {
            for (ChunkPos chunk : chunks) {
                server.getChunkSource().removeRegionTicket(TicketType.PORTAL, chunk, 2, landing);
            }
        }));
    }

    @Override
    protected void onFallBegun(BlockPos target) {
        if (this.level() instanceof ServerLevel server) {
            this.fallTarget = target.immutable();

            server.getChunkSource().addRegionTicket(FALL_TICKET, new ChunkPos(this.fallTarget), 2,
                    this.fallTarget);
            server.getChunk(target.getX() >> 4, target.getZ() >> 4);
        }
    }

    private void releaseFallTarget(ServerLevel server) {
        if (this.fallTarget == null) {
            return;
        }
        server.getChunkSource().removeRegionTicket(FALL_TICKET,
                new ChunkPos(this.fallTarget), 2, this.fallTarget);
        this.fallTarget = null;
    }

    protected BlockPos resolveLanding(ServerLevel server) {
        return this.anchor;
    }

    protected void impactEffects(ServerLevel server, BlockPos landing) {
        double x = landing.getX() + 0.5D;
        double y = landing.getY() + 1.0D;
        double z = landing.getZ() + 0.5D;
        server.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS,
                Config.IMPACT_SOUND_VOLUME.get().floatValue(),
                Config.IMPACT_SOUND_PITCH.get().floatValue());
        server.playSound(null, x, y, z, ModSounds.CAPSULE_IMPACT.get(), SoundSource.BLOCKS,
                Config.IMPACT_THUD_VOLUME.get().floatValue(),
                Config.IMPACT_THUD_PITCH.get().floatValue());
        if (Config.SCREEN_SHAKE.get()) {
            ShakeBurst.around(server, x, y, z, Config.SHAKE_RADIUS.get(), 25, 0);
        }
    }

    protected void beforeShock(ServerLevel server, BlockPos landing) {
    }

    protected void afterShock(ServerLevel server, BlockPos landing) {
    }

    protected void afterImpact(ServerLevel server, BlockPos landing) {
    }

    protected abstract void placeCargo(ServerLevel server, BlockPos landing);

    protected Set<UUID> shockExclusions(ServerLevel server) {
        return Set.of();
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (this.level() instanceof ServerLevel server) {
            this.releaseFallTarget(server);
        }
        super.remove(reason);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        this.inventory.save(tag);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.inventory.load(tag);
    }
}
