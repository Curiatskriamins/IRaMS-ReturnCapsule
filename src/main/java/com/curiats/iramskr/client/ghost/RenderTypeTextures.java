package com.curiats.iramskr.client.ghost;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.lang.reflect.Field;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

public final class RenderTypeTextures {
    private static final Map<RenderType, RenderType> CACHE = new IdentityHashMap<>();
    private static final Map<RenderType, Boolean> TEXTURE_CACHE = new IdentityHashMap<>();

    private RenderTypeTextures() {
    }

    public static boolean isEntityFormat(RenderType type) {
        try {
            return DefaultVertexFormat.NEW_ENTITY.equals(type.format());
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean hasTexture(RenderType type) {
        synchronized (TEXTURE_CACHE) {
            Boolean value = TEXTURE_CACHE.get(type);
            if (value == null) {
                value = textureOf(type) != null;
                TEXTURE_CACHE.put(type, value);
            }
            return value;
        }
    }

    public static RenderType translucent(ResourceLocation texture) {
        return RenderType.entityTranslucent(texture);
    }

    public static RenderType ghostType(RenderType type) {
        if (type == null) {
            return null;
        }
        synchronized (CACHE) {
            RenderType ghost = CACHE.get(type);
            if (ghost != null) {
                return ghost;
            }
            ghost = map(type);
            CACHE.put(type, ghost);
            return ghost;
        }
    }

    private static RenderType map(RenderType type) {
        try {
            if (!DefaultVertexFormat.NEW_ENTITY.equals(type.format())) {
                return type;
            }
            ResourceLocation texture = textureOf(type);
            return texture != null ? RenderType.entityTranslucent(texture) : type;
        } catch (Throwable ignored) {
            return type;
        }
    }

    private static ResourceLocation textureOf(RenderType type) {
        try {
            Object state = readField(type, RenderType.CompositeState.class.getName());
            if (state == null) {
                return null;
            }
            Object textureState = readTextureState(state);
            if (textureState == null) {
                return null;
            }
            Object texture = readField(textureState, Optional.class.getName());
            if (texture instanceof Optional<?> optional && optional.isPresent()
                    && optional.get() instanceof ResourceLocation location) {
                return location;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Object readTextureState(Object value) {
        for (Class<?> type = value.getClass(); type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (field.getType().getName().endsWith("TextureStateShard")) {
                    try {
                        field.setAccessible(true);
                        return field.get(value);
                    } catch (Throwable ignored) {
                        return null;
                    }
                }
            }
        }
        return null;
    }

    private static Object readField(Object value, String fieldType) {
        for (Class<?> type = value.getClass(); type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (field.getType().getName().equals(fieldType)) {
                    try {
                        field.setAccessible(true);
                        return field.get(value);
                    } catch (Throwable ignored) {
                        return null;
                    }
                }
            }
        }
        return null;
    }
}
