package com.curiats.iramskr.nav;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.chunk.ChunkAccess;

@Mod.EventBusSubscriber(modid = com.curiats.iramskr.IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class NavLod {
    private static final int MAX_CHUNKS_PER_DIMENSION = 4096;

    private static final int CELL = 4;
    private static final int CELLS_PER_CHUNK = 16 / CELL;
    private static final double USE_DISTANCE = 48.0D;
    private static final int SEARCH_CELLS = 16;
    private static final int MAX_VISITED = 400;
    private static final int CACHE_TICKS = 300;
    private static final int BUILDS_PER_TICK = 6;

    private static final Map<ResourceKey<Level>, Map<Long, CoarseChunk>> CACHE = new HashMap<>();
    private static int builtThisTick;
    private static long builtTickStamp = Long.MIN_VALUE;

    @Nullable
    public static BlockPos waypoint(Entity mob, double targetX, double targetZ) {
        if (!(mob.level() instanceof ServerLevel level)) {
            return null;
        }
        double dx = targetX - mob.getX();
        double dz = targetZ - mob.getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);
        if (flat <= USE_DISTANCE) {
            return null;
        }
        double reach = Math.min(flat, SEARCH_CELLS * CELL);
        double anchorX = mob.getX() + dx / flat * reach;
        double anchorZ = mob.getZ() + dz / flat * reach;

        int startX = Math.floorDiv((int) Math.floor(mob.getX()), CELL);
        int startZ = Math.floorDiv((int) Math.floor(mob.getZ()), CELL);
        int goalX = Math.floorDiv((int) Math.floor(anchorX), CELL);
        int goalZ = Math.floorDiv((int) Math.floor(anchorZ), CELL);

        int minX = Math.min(startX, goalX) - 3;
        int maxX = Math.max(startX, goalX) + 3;
        int minZ = Math.min(startZ, goalZ) - 3;
        int maxZ = Math.max(startZ, goalZ) + 3;
        int aroundY = mob.blockPosition().getY();

        Coarse grid = build(level, minX, minZ, maxX, maxZ, aroundY);
        List<long[]> path = search(grid, startX - minX, startZ - minZ, goalX - minX, goalZ - minZ, minX, minZ, aroundY);
        if (path == null || path.isEmpty()) {
            return null;
        }
        long[] chosen = path.get(0);
        for (long[] node : path) {
            double cx = node[0] * CELL + CELL / 2.0D;
            double cz = node[1] * CELL + CELL / 2.0D;
            if (Math.hypot(cx - mob.getX(), cz - mob.getZ()) >= 12.0D) {
                chosen = node;
                break;
            }
        }
        return new BlockPos((int) Math.floor(chosen[0] * CELL + CELL / 2.0D),
                (int) chosen[2],
                (int) Math.floor(chosen[1] * CELL + CELL / 2.0D));
    }

    private static Coarse build(ServerLevel level, int minX, int minZ, int maxX, int maxZ, int aroundY) {
        Coarse grid = new Coarse(minX, minZ, maxX - minX + 1, maxZ - minZ + 1);
        int minChunkX = Math.floorDiv(minX, CELLS_PER_CHUNK);
        int maxChunkX = Math.floorDiv(maxX, CELLS_PER_CHUNK);
        int minChunkZ = Math.floorDiv(minZ, CELLS_PER_CHUNK);
        int maxChunkZ = Math.floorDiv(maxZ, CELLS_PER_CHUNK);
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                CoarseChunk chunk = coarseChunk(level, chunkX, chunkZ, aroundY);
                if (chunk == null) {
                    continue;
                }
                for (int i = 0; i < CELLS_PER_CHUNK; i++) {
                    for (int j = 0; j < CELLS_PER_CHUNK; j++) {
                        int cellX = chunkX * CELLS_PER_CHUNK + i;
                        int cellZ = chunkZ * CELLS_PER_CHUNK + j;
                        if (cellX < minX || cellX > maxX || cellZ < minZ || cellZ > maxZ) {
                            continue;
                        }
                        int offset = i * CELLS_PER_CHUNK + j;
                        grid.set(cellX - minX, cellZ - minZ, chunk.surface[offset], chunk.passable[offset]);
                    }
                }
            }
        }
        return grid;
    }

    @Nullable
    private static CoarseChunk coarseChunk(ServerLevel level, int chunkX, int chunkZ, int aroundY) {
        int yBand = Math.floorDiv(aroundY, 8);
        long key = ((long) chunkX << 40) ^ ((long) chunkZ << 8) ^ (yBand & 0xFFL);
        Map<Long, CoarseChunk> byLevel = CACHE.computeIfAbsent(level.dimension(),
                k -> new LinkedHashMap<>(64, 0.75F, true) {
                    @Override
                    protected boolean removeEldestEntry(Map.Entry<Long, CoarseChunk> eldest) {
                        return size() > MAX_CHUNKS_PER_DIMENSION;
                    }
                });
        CoarseChunk cached = byLevel.get(key);
        long now = level.getGameTime();
        if (cached != null && now - cached.tick < CACHE_TICKS) {
            return cached;
        }
        if (builtTickStamp != now) {
            builtTickStamp = now;
            builtThisTick = 0;
        }
        if (builtThisTick >= BUILDS_PER_TICK) {
            return cached;
        }
        ChunkAccess chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
        if (chunk == null) {
            return null;
        }
        builtThisTick++;
        CoarseChunk result = new CoarseChunk(now);
        for (int i = 0; i < CELLS_PER_CHUNK; i++) {
            for (int j = 0; j < CELLS_PER_CHUNK; j++) {
                int offset = i * CELLS_PER_CHUNK + j;
                int walkable = 0;
                int sum = 0;
                int minY = Integer.MAX_VALUE;
                int maxY = Integer.MIN_VALUE;
                for (int sx = 0; sx < CELL; sx += CELL - 1) {
                    for (int sz = 0; sz < CELL; sz += CELL - 1) {
                        int x = chunkX * 16 + i * CELL + sx;
                        int z = chunkZ * 16 + j * CELL + sz;
                        int y = nearestFloor(level, x, z, aroundY);
                        if (y == Integer.MIN_VALUE) {
                            continue;
                        }
                        walkable++;
                        sum += y;
                        minY = Math.min(minY, y);
                        maxY = Math.max(maxY, y);
                    }
                }
                if (walkable == 4 && maxY - minY <= 1) {
                    result.surface[offset] = sum / walkable;
                    result.passable[offset] = true;
                }
            }
        }
        byLevel.put(key, result);
        return result;
    }

    private static int nearestFloor(ServerLevel level, int x, int z, int aroundY) {
        for (int d = 0; d <= 8; d++) {
            int down = aroundY - d;
            if (usable(level, new BlockPos(x, down, z))) {
                return down;
            }
            if (d > 0) {
                int up = aroundY + d;
                if (usable(level, new BlockPos(x, up, z))) {
                    return up;
                }
            }
        }
        return Integer.MIN_VALUE;
    }

    private static boolean hazard(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return false;
        }
        if (state.is(Blocks.COBWEB) || state.is(Blocks.TRIPWIRE) || state.is(Blocks.TRIPWIRE_HOOK)
                || state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE) || state.is(Blocks.MAGMA_BLOCK)
                || state.is(Blocks.CACTUS) || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.POWDER_SNOW)
                || state.is(Blocks.LAVA) || state.is(Blocks.WATER) || state.is(Blocks.SCAFFOLDING)) {
            return true;
        }
        if (state.is(BlockTags.TRAPDOORS) && !state.getValue(TrapDoorBlock.OPEN)) {
            return true;
        }
        return state.is(BlockTags.CLIMBABLE) && !state.is(Blocks.LADDER);
    }

    private static boolean usable(ServerLevel level, BlockPos pos) {
        if (hazard(level, pos) || hazard(level, pos.above())) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (!state.isSolid() || state.getCollisionShape(level, pos).isEmpty()) {
            return false;
        }
        if (!level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) {
            return false;
        }
        return level.getBlockState(pos.above(2)).getCollisionShape(level, pos.above(2)).isEmpty();
    }

    @Nullable
    private static List<long[]> search(Coarse grid, int sx, int sz, int gx, int gz,
                                       int minX, int minZ, int aroundY) {
        if (!grid.passable(sx, sz) || !grid.passable(gx, gz)) {
            return null;
        }
        int width = grid.width;
        int startIndex = sz * width + sx;
        PriorityQueue<Open> queue = new PriorityQueue<>();
        Map<Integer, Integer> cost = new HashMap<>();
        Map<Integer, int[]> parent = new HashMap<>();
        queue.add(new Open(startIndex, 0, heuristic(sx, sz, gx, gz)));
        cost.put(startIndex, 0);
        int expanded = 0;
        int best = startIndex;
        double bestH = heuristic(sx, sz, gx, gz);
        while (!queue.isEmpty() && expanded < MAX_VISITED) {
            Open open = queue.poll();
            if (cost.getOrDefault(open.index, Integer.MAX_VALUE) < open.g) {
                continue;
            }
            expanded++;
            int cx = open.index % width;
            int cz = open.index / width;
            if (cx == gx && cz == gz) {
                best = open.index;
                break;
            }
            double hval = heuristic(cx, cz, gx, gz);
            if (hval < bestH) {
                bestH = hval;
                best = open.index;
            }
            int curY = grid.surface[cz * width + cx];
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                int nx = cx + dir.getStepX();
                int nz = cz + dir.getStepZ();
                if (!grid.passable(nx, nz)) {
                    continue;
                }
                if (dir.getStepX() != 0 && dir.getStepZ() != 0
                        && (!grid.passable(cx + dir.getStepX(), cz) || !grid.passable(cx, cz + dir.getStepZ()))) {
                    continue;
                }
                if (Math.abs(grid.surface[nz * width + nx] - curY) > 1) {
                    continue;
                }
                int ni = nz * width + nx;
                int ng = open.g + (dir.getStepX() != 0 && dir.getStepZ() != 0 ? 14 : 10);
                if (ng >= cost.getOrDefault(ni, Integer.MAX_VALUE)) {
                    continue;
                }
                cost.put(ni, ng);
                parent.put(ni, new int[]{cx, cz});
                queue.add(new Open(ni, ng, heuristic(nx, nz, gx, gz)));
            }
        }
        List<long[]> path = new ArrayList<>();
        int at = best;
        int guard = 0;
        while (at != startIndex && guard++ < MAX_VISITED) {
            int cx = at % width;
            int cz = at / width;
            path.add(new long[]{minX + cx, minZ + cz, grid.surface[at]});
            int[] p = parent.get(at);
            if (p == null) {
                break;
            }
            at = p[1] * width + p[0];
        }
        return path;
    }

    private static double heuristic(int x, int z, int gx, int gz) {
        return Math.abs(x - gx) + Math.abs(z - gz);
    }

    private record Open(int index, int g, double h) implements Comparable<Open> {
        @Override
        public int compareTo(Open other) {
            return Double.compare(g + h, other.g + other.h);
        }
    }

    private static final class CoarseChunk {
        final int[] surface = new int[CELLS_PER_CHUNK * CELLS_PER_CHUNK];
        final boolean[] passable = new boolean[CELLS_PER_CHUNK * CELLS_PER_CHUNK];
        final long tick;

        CoarseChunk(long tick) {
            this.tick = tick;
            java.util.Arrays.fill(this.surface, Integer.MIN_VALUE);
        }
    }

    private static final class Coarse {
        final int minX;
        final int minZ;
        final int width;
        final int height;
        final int[] surface;
        final boolean[] passable;

        Coarse(int minX, int minZ, int width, int height) {
            this.minX = minX;
            this.minZ = minZ;
            this.width = width;
            this.height = height;
            this.surface = new int[width * height];
            this.passable = new boolean[width * height];
            java.util.Arrays.fill(this.surface, Integer.MIN_VALUE);
        }

        void set(int x, int z, int y, boolean ok) {
            int i = z * width + x;
            if (i < 0 || i >= surface.length || x < 0 || x >= width || z < 0 || z >= height) {
                return;
            }
            surface[i] = y;
            passable[i] = ok && y != Integer.MIN_VALUE;
        }

        boolean passable(int x, int z) {
            if (x < 0 || z < 0 || x >= width || z >= height) {
                return false;
            }
            return passable[z * width + x];
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        CACHE.clear();
    }

    private NavLod() {
    }
}
