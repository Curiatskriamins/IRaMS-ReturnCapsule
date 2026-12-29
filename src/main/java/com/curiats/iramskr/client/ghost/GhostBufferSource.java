package com.curiats.iramskr.client.ghost;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

public final class GhostBufferSource implements MultiBufferSource {
    private final MultiBufferSource delegate;
    private final float alpha;
    private final ResourceLocation fallbackTexture;

    public GhostBufferSource(MultiBufferSource delegate, float alpha,
                             ResourceLocation fallbackTexture) {
        this.delegate = delegate;
        this.alpha = alpha;
        this.fallbackTexture = fallbackTexture;
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        RenderType ghostType = RenderTypeTextures.ghostType(type);
        if (fallbackTexture != null && RenderTypeTextures.isEntityFormat(type)
                && !RenderTypeTextures.hasTexture(type)) {
            ghostType = RenderTypeTextures.translucent(fallbackTexture);
        }
        VertexConsumer consumer = delegate.getBuffer(ghostType);
        return RenderTypeTextures.isEntityFormat(ghostType)
                ? new GhostVertexConsumer(consumer, alpha) : consumer;
    }
}
