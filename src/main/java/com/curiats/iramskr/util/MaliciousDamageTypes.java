package com.curiats.iramskr.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.curiats.iramskr.Config;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.damagesource.DamageSource;

public final class MaliciousDamageTypes {
    private static final Set<String> RECORDED = ConcurrentHashMap.newKeySet();

    public static boolean isBlacklisted(MinecraftServer server, DamageSource source) {
        String id = damageTypeId(source);
        if (id == null) {
            return false;
        }
        if (matchesConfig(id)) {
            return true;
        }
        if (server == null) {
            return false;
        }
        for (String entry : recorded(server)) {
            if (matches(entry, id)) {
                return true;
            }
        }
        return false;
    }

    public static void record(MinecraftServer server, DamageSource source) {
        String id = damageTypeId(source);
        if (id != null) {
            RECORDED.add(id);
        }
    }

    public static boolean add(MinecraftServer server, String raw) {
        String id = normalize(raw);
        if (id == null) {
            return false;
        }
        return RECORDED.add(id);
    }

    public static boolean remove(MinecraftServer server, String raw) {
        String id = normalize(raw);
        if (id == null) {
            return false;
        }
        return RECORDED.remove(id);
    }

    public static List<String> list(MinecraftServer server) {
        List<String> result = new ArrayList<>(RECORDED);
        try {
            for (Object raw : Config.PURSUIT_DAMAGE_BLACKLIST.get()) {
                String entry = raw == null ? "" : String.valueOf(raw).trim();
                if (!entry.isEmpty() && !result.contains(entry)) {
                    result.add(entry);
                }
            }
        } catch (RuntimeException ignored) {
        }
        return result;
    }

    private static List<String> recorded(MinecraftServer server) {
        return new ArrayList<>(RECORDED);
    }

    private static boolean matchesConfig(String id) {
        try {
            for (Object raw : Config.PURSUIT_DAMAGE_BLACKLIST.get()) {
                String entry = raw == null ? "" : String.valueOf(raw).trim();
                if (matches(entry, id)) {
                    return true;
                }
            }
        } catch (RuntimeException ignored) {
        }
        return false;
    }

    private static boolean matches(String entry, String id) {
        if (entry == null || entry.isEmpty()) {
            return false;
        }
        if (entry.equals(id)) {
            return true;
        }
        return entry.endsWith("*") && id.startsWith(entry.substring(0, entry.length() - 1));
    }

    private static String normalize(String raw) {
        if (raw == null) {
            return null;
        }
        String id = raw.trim().toLowerCase();
        if (id.endsWith(":*")) {
            String namespace = id.substring(0, id.length() - 2);
            return ResourceLocation.isValidNamespace(namespace) ? id : null;
        }
        if (id.endsWith("*")) {
            String namespace = id.substring(0, id.length() - 1);
            return ResourceLocation.isValidNamespace(namespace) ? namespace + "*" : null;
        }
        ResourceLocation parsed = ResourceLocation.tryParse(id);
        return parsed == null ? null : parsed.toString();
    }

    private static String damageTypeId(DamageSource source) {
        return source.typeHolder().unwrapKey().map(key -> key.location().toString()).orElse(null);
    }

    private MaliciousDamageTypes() {
    }
}
