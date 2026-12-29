package com.curiats.iramskr.util;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.mixin.accessor.PersistentEntityStorageAccessor;
import com.curiats.iramskr.mixin.accessor.ServerLevelEntityStorageAccessor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.storage.EntityStorage;
import net.minecraft.world.level.chunk.storage.RegionFile;
import net.minecraft.world.level.entity.ChunkEntities;
import net.minecraft.world.level.entity.EntityPersistentStorage;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import net.minecraft.world.level.storage.LevelResource;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import java.util.zip.InflaterInputStream;

public final class CDCHODisk {

    private static final Pattern REGION = Pattern.compile("r\\.(-?\\d+)\\.(-?\\d+)\\.mca");

    private record Candidate(ChunkPos pos, boolean hasPlayer) {
    }

    public static int purge(MinecraftServer server) {
        Path root = server.getWorldPath(LevelResource.ROOT);
        Map<Path, ServerLevel> levels = new HashMap<>();
        for (ServerLevel level : server.getAllLevels()) {
            levels.put(entityFolder(root, level).toAbsolutePath().normalize(), level);
        }
        int removed = 0;
        try (Stream<Path> walk = Files.walk(root, 8)) {
            for (Path file : walk.filter(Files::isRegularFile).toList()) {
                Path parent = file.getParent();
                if (parent == null || !isEntityFolder(root, parent)) {
                    continue;
                }
                Matcher matcher = REGION.matcher(file.getFileName().toString());
                if (!matcher.matches()) {
                    continue;
                }
                int regionX = Integer.parseInt(matcher.group(1));
                int regionZ = Integer.parseInt(matcher.group(2));
                ServerLevel level = levels.get(parent.toAbsolutePath().normalize());
                try {
                    List<Candidate> candidates = readCandidates(file, regionX, regionZ);
                    if (candidates.isEmpty()) {
                        continue;
                    }
                    if (level != null) {
                        removed += clearThroughStorage(level, candidates);
                    } else {
                        removed += clearUnloadedDimension(file, parent, candidates);
                    }
                } catch (Throwable throwable) {
                    IramskrMod.LOGGER.warn("[cdcho] failed to purge {}: {}",
                            file, throwable.toString());
                }
            }
        } catch (Throwable throwable) {
            IramskrMod.LOGGER.warn("[cdcho] disk purge failed: {}", throwable.toString());
        }
        return removed;
    }

    private static int clearThroughStorage(ServerLevel level, List<Candidate> candidates) {
        EntityStorage storage = storage(level);
        if (storage == null) {
            IramskrMod.LOGGER.warn("[cdcho] no EntityStorage for {}, skipped disk purge",
                    level.dimension().location());
            return 0;
        }
        int count = 0;
        for (Candidate candidate : candidates) {
            if (candidate.hasPlayer()) {
                continue;
            }
            ChunkPos pos = candidate.pos();
            if (level.getChunkSource().getChunkNow(pos.x, pos.z) != null) {
                continue;
            }
            storage.storeEntities(new ChunkEntities<>(pos, List.of()));
            count++;
        }
        if (count > 0) {
            storage.flush(false);
        }
        return count;
    }

    private static EntityStorage storage(ServerLevel level) {
        try {
            PersistentEntitySectionManager<Entity> manager =
                    ((ServerLevelEntityStorageAccessor) level).iramskr$getEntityManager();
            EntityPersistentStorage<Entity> storage =
                    ((PersistentEntityStorageAccessor) manager).iramskr$getPermanentStorage();
            return storage instanceof EntityStorage entityStorage ? entityStorage : null;
        } catch (Throwable throwable) {
            IramskrMod.LOGGER.warn("[cdcho] EntityStorage access failed: {}",
                    throwable.toString());
            return null;
        }
    }

    private static int clearUnloadedDimension(Path file, Path folder, List<Candidate> candidates)
            throws Exception {
        Path backup = file.resolveSibling(file.getFileName().toString() + ".iramskr.bak");
        if (!Files.exists(backup)) {
            Files.copy(file, backup, StandardCopyOption.COPY_ATTRIBUTES);
        }
        int removed = 0;
        try (RegionFile region = new RegionFile(file, folder, true)) {
            for (Candidate candidate : candidates) {
                ChunkPos pos = candidate.pos();
                if (!region.hasChunk(pos)) {
                    continue;
                }
                CompoundTag chunk;
                try (DataInputStream in = region.getChunkDataInputStream(pos)) {
                    if (in == null) {
                        continue;
                    }
                    chunk = NbtIo.read(in);
                }
                if (chunk == null) {
                    continue;
                }
                ListTag entities = chunk.getList("Entities", Tag.TAG_COMPOUND);
                ListTag kept = new ListTag();
                boolean changed = false;
                for (int index = 0; index < entities.size(); index++) {
                    CompoundTag entity = entities.getCompound(index);
                    if ("minecraft:player".equals(entity.getString("id"))) {
                        kept.add(entity);
                    } else {
                        changed = true;
                        removed++;
                    }
                }
                if (!changed) {
                    continue;
                }
                chunk.put("Entities", kept);
                try (DataOutputStream out = region.getChunkDataOutputStream(pos)) {
                    NbtIo.write(chunk, out);
                }
            }
            region.flush();
        }
        return removed;
    }

    private static List<Candidate> readCandidates(Path file, int regionX, int regionZ) throws Exception {
        List<Candidate> candidates = new ArrayList<>();
        try (RandomAccessFile raf = new RandomAccessFile(file.toFile(), "r")) {
            long fileLength = raf.length();
            if (fileLength < 8192L) {
                return candidates;
            }
            byte[] header = new byte[8192];
            raf.readFully(header);
            ByteBuffer buffer = ByteBuffer.wrap(header);
            for (int index = 0; index < 1024; index++) {
                int location = buffer.getInt(index * 4);
                if (location == 0) {
                    continue;
                }
                long offset = ((location >>> 8) & 0xFFFFFFL) * 4096L;
                if (offset + 5L > fileLength) {
                    continue;
                }
                raf.seek(offset);
                int length = raf.readInt();
                int compression = raf.readUnsignedByte();
                if (length <= 1 || length > 64 * 1024 * 1024) {
                    continue;
                }
                if ((compression & 0x80) != 0) {
                    continue;
                }
                byte[] payload = new byte[length - 1];
                raf.readFully(payload);
                InputStream stream;
                switch (compression & 0x7F) {
                    case 1 -> stream = new GZIPInputStream(new ByteArrayInputStream(payload));
                    case 2 -> stream = new InflaterInputStream(new ByteArrayInputStream(payload));
                    case 3 -> stream = new ByteArrayInputStream(payload);
                    default -> {
                        continue;
                    }
                }
                CompoundTag tag;
                try (DataInputStream in = new DataInputStream(stream)) {
                    tag = NbtIo.read(in);
                } catch (Throwable ignored) {
                    continue;
                }
                if (tag == null) {
                    continue;
                }
                ListTag entities = tag.getList("Entities", Tag.TAG_COMPOUND);
                boolean nonPlayer = false;
                boolean player = false;
                for (int entityIndex = 0; entityIndex < entities.size(); entityIndex++) {
                    if ("minecraft:player".equals(entities.getCompound(entityIndex).getString("id"))) {
                        player = true;
                    } else {
                        nonPlayer = true;
                    }
                }
                if (nonPlayer) {
                    int localX = index & 31;
                    int localZ = index >>> 5;
                    candidates.add(new Candidate(new ChunkPos(regionX * 32 + localX, regionZ * 32 + localZ),
                            player));
                }
            }
        }
        return candidates;
    }

    private static boolean isEntityFolder(Path root, Path folder) {
        Path rel = root.toAbsolutePath().normalize().relativize(folder.toAbsolutePath().normalize());
        int count = rel.getNameCount();
        if (count == 1) {
            return "entities".equals(rel.getName(0).toString());
        }
        if (count == 2) {
            String first = rel.getName(0).toString();
            return ("DIM-1".equals(first) || "DIM1".equals(first))
                    && "entities".equals(rel.getName(1).toString());
        }
        return count == 4
                && "dimensions".equals(rel.getName(0).toString())
                && "entities".equals(rel.getName(3).toString());
    }

    private static Path entityFolder(Path root, ServerLevel level) {
        if (level.dimension() == Level.OVERWORLD) {
            return root.resolve("entities");
        }
        if (level.dimension() == Level.NETHER) {
            return root.resolve("DIM-1").resolve("entities");
        }
        if (level.dimension() == Level.END) {
            return root.resolve("DIM1").resolve("entities");
        }
        return root.resolve("dimensions")
                .resolve(level.dimension().location().getNamespace())
                .resolve(level.dimension().location().getPath())
                .resolve("entities");
    }

    private CDCHODisk() {
    }
}
