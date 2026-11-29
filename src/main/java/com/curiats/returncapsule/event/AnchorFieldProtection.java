package com.curiats.returncapsule.event;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.util.AnchorField;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.living.LivingDestroyBlockEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The anchor's field also refuses every kind of destruction.
 *
 * <p>Mob-caused block destruction is cancelled at the event level. Whatever still slips through (fire, lava, unknown
 * paths) is restored from a block state + full block entity NBT snapshot, and the restore never drops items.</p>
 */
@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AnchorFieldProtection {

    private record SavedBlock(BlockState state, CompoundTag blockEntity) {
    }

    private static final Map<ResourceKey<Level>, Map<BlockPos, SavedBlock>> SNAPSHOTS = new ConcurrentHashMap<>();

    private static final Map<ResourceKey<Level>, Set<Long>> CAPTURED_SECTIONS = new ConcurrentHashMap<>();

    private static int tick;

    // ---------- prevention
    @SubscribeEvent
    public static void onMobBreakBlock(LivingDestroyBlockEvent event) {
        if (event.getEntity() instanceof Player || event.getEntity().level().isClientSide) {
            return;
        }
        if (AnchorField.covers((ServerLevel) event.getEntity().level(), event.getPos().getCenter())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onMobGriefing(EntityMobGriefingEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof Player || !(entity.level() instanceof ServerLevel level)) {
            return;
        }
        if (AnchorField.covers(level, entity.position())) {
            event.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Entity source = event.getExplosion().getDirectSourceEntity();
        if (source instanceof Player) {
            // Player demolition inside the field is allowed; forget those blocks so the snapshot does not put them back.
            Map<BlockPos, SavedBlock> snapshot = snapshots(level);
            for (BlockPos pos : event.getAffectedBlocks()) {
                if (AnchorField.covers(level, pos.getCenter())) {
                    snapshot.remove(pos);
                }
            }
            return;
        }
        event.getAffectedBlocks().removeIf(pos -> AnchorField.covers(level, pos.getCenter()));
    }

    // ---------- player edits update the snapshot instead of being reverted
    @SubscribeEvent
    public static void onPlayerBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            snapshots(level).remove(event.getPos());
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            BlockPos pos = event.getBlockSnapshot().getPos();
            // Only field blocks matter; snapshots for everything else grew without bound on long servers.
            if (AnchorField.covers(level, pos.getCenter())) {
                snapshots(level).put(pos, save(level, pos));
            }
        }
    }

    // ---------- capture + restore
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = event.getServer();
        if (server == null || ++tick % 5 != 0) {
            return;
        }
        for (ServerLevel level : server.getAllLevels()) {
            captureSections(level);
            if (tick % 20 == 0) {
                restore(level);
            }
        }
    }

    /** True when a mob is currently destroying this block inside the anchor field. */
    public static boolean shouldBlockDestruction(Level level, BlockPos pos) {
        net.minecraft.world.entity.Entity actor = com.curiats.returncapsule.util.TickingContext.current();
        return actor != null && shouldBlockDestruction(level, pos, actor);
    }

    /** Same, but attributes the attempt through the explicit breaker from destroyBlock. */
    public static boolean shouldBlockDestruction(Level level, BlockPos pos, net.minecraft.world.entity.Entity breaker) {
        if (!(level instanceof ServerLevel server) || !AnchorField.covers(server, pos.getCenter())) {
            return false;
        }
        if (breaker == null) {
            breaker = com.curiats.returncapsule.util.TickingContext.current();
        }
        return breaker instanceof net.minecraft.world.entity.LivingEntity
                && !(breaker instanceof net.minecraft.world.entity.player.Player);
    }

    private static Map<BlockPos, SavedBlock> snapshots(ServerLevel level) {
        return SNAPSHOTS.computeIfAbsent(level.dimension(), key -> new ConcurrentHashMap<>());
    }

    /** Captures one covered block section per pass until the whole field around every holder is stored. */
    private static void captureSections(ServerLevel level) {
        Set<Long> captured = CAPTURED_SECTIONS.computeIfAbsent(level.dimension(), key -> ConcurrentHashMap.newKeySet());
        int budget = 2;
        for (ServerPlayer player : level.players()) {
            if (budget <= 0) {
                return;
            }
            if (player.isSpectator() || !AnchorField.held(player)) {
                continue;
            }
            AABB area = AnchorField.area(player);
            int minChunkX = (int) Math.floor(area.minX) >> 4;
            int maxChunkX = (int) Math.floor(area.maxX) >> 4;
            int minChunkZ = (int) Math.floor(area.minZ) >> 4;
            int maxChunkZ = (int) Math.floor(area.maxZ) >> 4;
            int minSection = (int) Math.floor(area.minY) >> 4;
            int maxSection = (int) Math.floor(area.maxY) >> 4;
            for (int chunkX = minChunkX; chunkX <= maxChunkX && budget > 0; chunkX++) {
                for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ && budget > 0; chunkZ++) {
                    for (int section = minSection; section <= maxSection && budget > 0; section++) {
                        long key = sectionKey(chunkX, section, chunkZ);
                        if (captured.contains(key)) {
                            continue;
                        }
                        captureSection(level, chunkX, section, chunkZ, area);
                        captured.add(key);
                        budget--;
                    }
                }
            }
        }
    }

    private static void captureSection(ServerLevel level, int chunkX, int section, int chunkZ, AABB area) {
        Map<BlockPos, SavedBlock> snapshot = snapshots(level);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        int baseY = section << 4;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = 0; y < 16; y++) {
                    cursor.set(baseX + x, baseY + y, baseZ + z);
                    if (!area.contains(cursor.getCenter())) {
                        continue;
                    }
                    BlockState state = level.getBlockState(cursor);
                    if (state.isAir()) {
                        continue;
                    }
                    BlockPos immutable = cursor.immutable();
                    snapshot.putIfAbsent(immutable, save(level, immutable));
                }
            }
        }
    }

    private static SavedBlock save(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        BlockEntity blockEntity = level.getBlockEntity(pos);
        return new SavedBlock(state, blockEntity == null ? null : blockEntity.saveWithFullMetadata());
    }

    /** Anything that lost its saved block is put back, block entity NBT included, without spawning drops. */
    private static void restore(ServerLevel level) {
        Map<BlockPos, SavedBlock> snapshot = snapshots(level);
        Iterator<Map.Entry<BlockPos, SavedBlock>> iterator = snapshot.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<BlockPos, SavedBlock> entry = iterator.next();
            BlockPos pos = entry.getKey();
            if (pos.getY() < level.getMinBuildHeight() || pos.getY() >= level.getMaxBuildHeight()) {
                iterator.remove();
                continue;
            }
            if (!AnchorField.covers(level, pos.getCenter())) {
                continue;
            }
            BlockState current = level.getBlockState(pos);
            if (!current.isAir()) {
                continue; // ordinary updates (crops, redstone, player edits) are not ours to revert
            }
            SavedBlock saved = entry.getValue();
            level.setBlock(pos, saved.state(), 3);
            if (saved.blockEntity() != null) {
                BlockEntity restored = level.getBlockEntity(pos);
                if (restored != null) {
                    restored.load(saved.blockEntity().copy());
                    restored.setChanged();
                }
            }
        }
    }

    private static long sectionKey(int chunkX, int section, int chunkZ) {
        return ((long) chunkX & 0x3FFFFF) << 42 | ((long) chunkZ & 0x3FFFFF) << 20 | (section & 0xFFFF);
    }

    private AnchorFieldProtection() {
    }
}
