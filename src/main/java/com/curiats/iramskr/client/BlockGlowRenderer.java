package com.curiats.iramskr.client;

import java.util.List;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.block.GlowBlockEntity;
import com.curiats.iramskr.registry.ModBlocks;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public class BlockGlowRenderer implements BlockEntityRenderer<GlowBlockEntity> {
    private static final ResourceLocation GLOBAL_GLOW =
            IramskrMod.id("textures/block/global_steel_beating_center_glow.png");
    private static final ResourceLocation CONSOLE_GLOW =
            IramskrMod.id("textures/block/integrated_space_center_console_glow.png");
    private static final RenderType GLOBAL_LAYER = RenderType.entityTranslucent(GLOBAL_GLOW);
    private static final RenderType CONSOLE_LAYER = RenderType.entityTranslucent(CONSOLE_GLOW);
    private static final float GLOW_INFLATE = 0.01F;
    private static final float GLOW_DEPTH_BIAS = 0.004F;

    public BlockGlowRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(GlowBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int overlay) {
        boolean global = blockEntity.getBlockState().is(ModBlocks.GLOBAL_STEEL_BEATING_CENTER.get());
        RenderType layer = global ? GLOBAL_LAYER : CONSOLE_LAYER;
        if (global || blockEntity.getBlockState().is(ModBlocks.INTEGRATED_SPACE_CENTER_CONSOLE.get())) {
            drawGlow(blockEntity, pose, buffer.getBuffer(layer));
        }
    }

    private static void drawGlow(GlowBlockEntity blockEntity, PoseStack pose, VertexConsumer consumer) {
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(blockEntity.getBlockState());
        List<BakedQuad> quads = model.getQuads(blockEntity.getBlockState(), null, RandomSource.create(42L));
        Matrix4f matrix = pose.last().pose();
        Matrix3f normalMatrix = pose.last().normal();
        int stride = DefaultVertexFormat.BLOCK.getIntegerSize();
        for (BakedQuad quad : quads) {
            TextureAtlasSprite sprite = quad.getSprite();
            float uSpan = sprite.getU1() - sprite.getU0();
            float vSpan = sprite.getV1() - sprite.getV0();
            int[] vertices = quad.getVertices();
            for (int vertex = 0; vertex < 4; vertex++) {
                int index = vertex * stride;
                float x = Float.intBitsToFloat(vertices[index]);
                float y = Float.intBitsToFloat(vertices[index + 1]);
                float z = Float.intBitsToFloat(vertices[index + 2]);
                float u = (Float.intBitsToFloat(vertices[index + 4]) - sprite.getU0()) / uSpan;
                float v = (Float.intBitsToFloat(vertices[index + 5]) - sprite.getV0()) / vSpan;
                int normal = vertices[index + 7];
                float nx = (byte) normal / 127.0F;
                float ny = (byte) (normal >> 8) / 127.0F;
                float nz = (byte) (normal >> 16) / 127.0F;
                Vector4f position = new Vector4f(
                        x + nx * GLOW_INFLATE,
                        y + ny * GLOW_INFLATE,
                        z + nz * GLOW_INFLATE,
                        1.0F).mul(matrix);
                position.z += GLOW_DEPTH_BIAS;
                consumer.vertex(position.x, position.y, position.z)
                        .color(255, 255, 255, 255)
                        .uv(u, v)
                        .overlayCoords(OverlayTexture.NO_OVERLAY)
                        .uv2(LightTexture.FULL_BRIGHT)
                        .normal(normalMatrix, nx, ny, nz)
                        .endVertex();
            }
        }
    }
}
