package com.curiats.returncapsule.client;

import java.util.function.Consumer;

import com.curiats.returncapsule.Config;
import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.client.geo.GeoModel;
import com.curiats.returncapsule.client.geo.GeoModelLoader;
import com.curiats.returncapsule.client.geo.GeoRenderer;
import com.curiats.returncapsule.entity.MannedCapsuleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class MannedCapsuleGeoModel {
    private static final ResourceLocation GEO = ReturnCapsuleMod.id("geo/manned_capsule.geo.json");

    public static final ResourceLocation TEXTURE = ReturnCapsuleMod.id("textures/entity/manned_capsule.png");

    public static final ResourceLocation GLOW_TEXTURE = ReturnCapsuleMod.id("textures/entity/manned_capsule_glow.png");

    private static final RenderType GLOW_LAYER = RenderType.entityTranslucent(GLOW_TEXTURE);

    private static final float SCALE = 2.0F;

    private static final float MODEL_SCALE = 1.0F / 16.0F;

    private static volatile MannedCapsuleGeoModel instance;

    private final GeoModel model;

    private MannedCapsuleGeoModel(GeoModel model) {
        this.model = model;
    }

    public static MannedCapsuleGeoModel get() {
        MannedCapsuleGeoModel local = instance;
        if (local == null) {
            synchronized (MannedCapsuleGeoModel.class) {
                local = instance;
                if (local == null) {
                    boolean hasGlow = Minecraft.getInstance().getResourceManager()
                            .getResource(GLOW_TEXTURE).isPresent();
                    local = new MannedCapsuleGeoModel(GeoModelLoader.load(GEO, hasGlow));
                    instance = local;
                }
            }
        }
        return local;
    }

    public static void reload() {
        instance = null;
        get();
    }

    public void render(PoseStack pose, MultiBufferSource buffer, int packedLight, int overlay) {
        if (this.model.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.scale(SCALE, SCALE, SCALE);
        GeoRenderer.render(this.model, pose, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),
                packedLight, overlay, 0.0F);
        if (this.model.hasGlow()) {
            GeoRenderer.render(this.model, pose, buffer.getBuffer(GLOW_LAYER),
                    LightTexture.FULL_BRIGHT, overlay, 0.0F);
        }
        pose.popPose();
    }

    public static void forEachThruster(Entity entity, Consumer<Vec3> consumer) {
        MannedCapsuleGeoModel local = get();
        float[] points = local.model.markerPoints();
        if (points.length < 3) {
            return;
        }
        double yaw = Math.toRadians(360.0D - entity.getYRot() + Config.MODEL_YAW_OFFSET.get().floatValue());
        double cos = Math.cos(yaw);
        double sin = Math.sin(yaw);
        double pitch = Math.toRadians(entity instanceof MannedCapsuleEntity capsule
                ? MannedAttitude.pitchDegrees(capsule) : 0.0F);
        double cosP = Math.cos(pitch);
        double sinP = Math.sin(pitch);
        for (int index = 0; index + 2 < points.length; index += 3) {
            double x = SCALE * (points[index] - local.model.centerX()) * MODEL_SCALE;
            double y = SCALE * (points[index + 1] - local.model.centerY()) * MODEL_SCALE;
            double z = SCALE * (points[index + 2] - local.model.centerZ()) * MODEL_SCALE;

            double pitchedY = y * cosP - z * sinP;
            double pitchedZ = y * sinP + z * cosP;
            double worldX = x * cos + pitchedZ * sin;
            double worldZ = -x * sin + pitchedZ * cos;
            consumer.accept(entity.position().add(worldX, pitchedY, worldZ));
        }
    }
}
