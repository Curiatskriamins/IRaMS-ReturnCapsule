package com.curiats.iramskr.client.ghost;

import com.curiats.iramskr.Config;
import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.util.PolycrystallineMatrixCore;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(modid = IramskrMod.MODID, value = Dist.CLIENT)
public final class GhostRenderManager {
    private static final Map<LivingEntity, Pending> PENDING = new LinkedHashMap<>();
    private static final Logger LOGGER = LoggerFactory.getLogger("IRaMS-Ghost");
    private static boolean inWorldRender;
    private static boolean replaying;
    private static int reportedErrors;
    private static Matrix4f worldProjection;
    private static float deferredPartial;
    private static Camera deferredCamera;
    private static Matrix4f deferredProjection;
    private static boolean deferredFlush;

    private GhostRenderManager() {
    }

    private static void report(String message, Throwable throwable) {
        if (reportedErrors++ < 5) {
            LOGGER.error("[GhostRender] " + message, throwable);
        }
    }

    @SubscribeEvent
    public static void onLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        if (replaying) {
            return;
        }
        try {
            boolean shadow = ShaderCompat.isShadowPass();
            if (!inWorldRender && !shadow) {
                return;
            }
            LivingEntity entity = event.getEntity();
            if (!shouldGhost(entity)) {
                return;
            }
            if (!shadow) {
                PENDING.put(entity, new Pending(entity, event.getRenderer(),
                        event.getPartialTick(), event.getPoseStack(), event.getPackedLight()));
            }
            event.setCanceled(true);
        } catch (Throwable throwable) {
            report("render capture failed", throwable);
        }
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            PENDING.clear();
            worldProjection = new Matrix4f(event.getProjectionMatrix());
            inWorldRender = true;
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            inWorldRender = false;
            deferredPartial = event.getPartialTick();
            deferredCamera = event.getCamera();
            deferredProjection = worldProjection != null
                    ? worldProjection : new Matrix4f(event.getProjectionMatrix());
            deferredFlush = true;
        }
    }

    @SubscribeEvent
    public static void onLogout(LoggingOut event) {
        PENDING.clear();
        inWorldRender = false;
        deferredFlush = false;
        deferredCamera = null;
        deferredProjection = null;
    }

    public static boolean shouldCaptureGeneric(LivingEntity entity) {
        return shouldGhost(entity);
    }

    public static boolean captureGeneric(LivingEntity entity, EntityRenderer renderer,
                                         float partial, PoseStack poseStack, int light) {
        if (!replaying && inWorldRender) {
            PENDING.put(entity, new Pending(entity, renderer, partial, poseStack, light));
            return true;
        }
        return false;
    }

    private static boolean shouldGhost(LivingEntity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null
                || entity.level() != minecraft.level) {
            return false;
        }
        if (!PolycrystallineMatrixCore.isActive(minecraft.player)) {
            return false;
        }
        if (!entity.isInvisible() || entity.isSpectator()) {
            return false;
        }
        if (!Config.GHOST_INCLUDE_ARMOR_STANDS.get() && entity instanceof ArmorStand) {
            return false;
        }
        if (entity == minecraft.player && minecraft.options.getCameraType() == CameraType.FIRST_PERSON) {
            return false;
        }
        if (Config.GHOST_ONLY_WITH_SHADER_PACK.get() && !ShaderCompat.shaderPackInUse()) {
            return false;
        }
        if (!Config.GHOST_VISIBLE_TO_EVERYONE.get() && !entity.isInvisibleTo(minecraft.player)) {
            return false;
        }
        double maxDistance = Config.GHOST_MAX_DISTANCE.get();
        return minecraft.player.distanceToSqr(entity) <= maxDistance * maxDistance;
    }

    private static void flush(float partial, Camera camera, Matrix4f projection) {
        try {
            flushUnsafe(partial, camera, projection);
        } catch (Throwable throwable) {
            PENDING.clear();
            report("ghost replay failed", throwable);
        }
    }

    public static void flushDeferred() {
        if (!deferredFlush) {
            return;
        }
        deferredFlush = false;
        float partial = deferredPartial;
        Camera camera = deferredCamera;
        Matrix4f projection = deferredProjection;
        deferredCamera = null;
        deferredProjection = null;
        if (camera != null && projection != null) {
            flush(partial, camera, projection);
        }
    }

    private static void flushUnsafe(float partial, Camera camera, Matrix4f projection) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            PENDING.clear();
            return;
        }
        ArrayList<Pending> pending = new ArrayList<>(PENDING.values());
        PENDING.clear();
        if (pending.isEmpty()) {
            return;
        }
        PoseStack modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushPose();
        Matrix4f oldProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting oldSorting = RenderSystem.getVertexSorting();
        float[] oldColor = RenderSystem.getShaderColor().clone();
        try {
            float alpha = Config.GHOST_ALPHA.get().floatValue();
            for (Pending ghost : pending) {
                if (ghost.entity.isRemoved() || ghost.entity.level() != minecraft.level) {
                    continue;
                }
                PoseStack pose = new PoseStack();
                pose.last().pose().set(ghost.pose);
                pose.last().normal().set(ghost.normal);
                RenderSystem.setProjectionMatrix(ghost.projection, ghost.sorting);
                modelViewStack.last().pose().set(new Matrix4f());
                RenderSystem.applyModelViewMatrix();
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                renderGhost(ghost.entity, ghost.renderer, pose, ghost.yaw, ghost.partial,
                        ghost.light, alpha);
            }
        } finally {
            RenderSystem.setShaderColor(oldColor[0], oldColor[1], oldColor[2], oldColor[3]);
            modelViewStack.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(oldProjection, oldSorting);
        }
    }

    private static void renderGhost(LivingEntity entity, EntityRenderer renderer, PoseStack pose,
                                    float yaw, float partial, int light, float alpha) {
        BufferBuilder builder = new BufferBuilder(1536);
        BufferSource bufferSource = MultiBufferSource.immediate(builder);
        ResourceLocation texture = null;
        try {
            texture = renderer.getTextureLocation(entity);
        } catch (Throwable ignored) {
        }
        boolean invisible = entity.isInvisible();
        replaying = true;
        entity.setInvisible(false);
        try {
            renderer.render(entity, yaw, partial, pose,
                    new GhostBufferSource(bufferSource, alpha, texture), light);
        } finally {
            entity.setInvisible(invisible);
            replaying = false;
        }
        bufferSource.endBatch();
    }

    private static final class Pending {
        final LivingEntity entity;
        final EntityRenderer renderer;
        final float partial;
        final float yaw;
        final int light;
        final Matrix4f pose;
        final Matrix3f normal;
        final Matrix4f projection;
        final VertexSorting sorting;

        Pending(LivingEntity entity, EntityRenderer renderer, float partial,
                PoseStack poseStack, int light) {
            this.entity = entity;
            this.renderer = renderer;
            this.partial = partial;
            this.yaw = Mth.lerp(partial, entity.yRotO, entity.getYRot());
            this.light = light;
            PoseStack.Pose pose = poseStack.last();
            this.pose = new Matrix4f(pose.pose());
            this.normal = new Matrix3f(pose.normal());
            this.projection = new Matrix4f(RenderSystem.getProjectionMatrix());
            this.sorting = RenderSystem.getVertexSorting();
        }
    }
}
