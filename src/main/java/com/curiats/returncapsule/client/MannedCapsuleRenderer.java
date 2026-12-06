package com.curiats.returncapsule.client;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.curiats.returncapsule.Config;
import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.client.Flare;
import com.curiats.returncapsule.entity.MannedCapsuleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class MannedCapsuleRenderer extends EntityRenderer<MannedCapsuleEntity> {
    private static final ResourceLocation FLARE = ReturnCapsuleMod
            .id("textures/entity/boom_flare.png");
    private static final double FLARE_CUTOFF = 60.0D;

    private static final double FLARE_MAX_ABOVE_PLAYER = 500.0D;

    private static final Set<UUID> LOGGED = ConcurrentHashMap.newKeySet();
    public MannedCapsuleRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 1.6F;
        this.shadowStrength = 0.9F;
    }

    @Override
    public ResourceLocation getTextureLocation(MannedCapsuleEntity entity) {
        return MannedCapsuleGeoModel.TEXTURE;
    }

    private static final Flare.Spec FLARE_SPEC =
            new Flare.Spec(FLARE, 5.0D, 0.4F, 2.0F, 256.0F,
                    Flare.Layer.BEHIND);

    @Override
    public void render(MannedCapsuleEntity entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.getVehicle() == entity
                && minecraft.options.getCameraType().isFirstPerson()) {
            return;
        }
        if (shouldDrawFlare(entity)) {
            Flare.render(entity, partialTick, pose, buffer, FLARE_SPEC);
        }
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(360.0F - entityYaw + Config.MODEL_YAW_OFFSET.get().floatValue()));
        pose.mulPose(Axis.XP.rotationDegrees(MannedAttitude.pitchDegrees(entity)));

        MannedCapsuleGeoModel.get().render(pose, buffer, packedLight, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private static boolean shouldDrawFlare(MannedCapsuleEntity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.player.getVehicle() == entity) {
            return false;
        }
        double gap = entity.getY() - entity.landingY();
        double abovePlayer = entity.getY() - minecraft.player.getY();
        return gap > FLARE_CUTOFF && abovePlayer < FLARE_MAX_ABOVE_PLAYER;
    }

    @Override
    protected boolean shouldShowName(MannedCapsuleEntity entity) {
        return false;
    }
}
