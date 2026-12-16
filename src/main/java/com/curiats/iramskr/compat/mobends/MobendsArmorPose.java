package com.curiats.iramskr.compat.mobends;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import javax.annotation.Nullable;

import org.joml.Matrix4f;

import net.minecraft.world.entity.Entity;

public final class MobendsArmorPose {
    public static final int PARTS = 6;
    public static final String[] FIELDS = {"bipedHead", "bipedBody", "bipedRightArm", "bipedLeftArm", "bipedRightLeg", "bipedLeftLeg"};
    public static final String[] BONES = {"head", "body", "rightArm", "leftArm", "rightLeg", "leftLeg"};
    public static final float[] REST_X = {0.0F, 0.0F, -5.0F, 5.0F, -1.9F, 1.9F};
    public static final float[] REST_Y = {0.0F, 0.0F, 2.0F, 2.0F, 12.0F, 12.0F};

    private static boolean resolved;
    private static Method currentFrame;
    private static Field frameData;
    private static Field frameModelPose;
    private static Method wornPiece;
    private static Field pieceFrames;
    private static Field pieceCuts;
    private static Field pieceAxis;
    private static Method getEntity;

    public static final class Pose {
        /** The layer's model pose, the pose stack the model is drawn under. */
        public final Matrix4f modelPose = new Matrix4f();
        /** Local (model-pose-relative) segment-0 transform per part, for posing a HumanoidModel. */
        public final Matrix4f[] locals = new Matrix4f[PARTS];
        /** Model-space frame per part and segment (all including the layer's model pose). */
        public final Matrix4f[][] frames = new Matrix4f[PARTS][];
        public final float[][] cuts = new float[PARTS][];
        public final int[] axes = new int[PARTS];
    }

    @Nullable
    public static Pose pose(Entity entity) {
        return pose(entity, true);
    }

    @Nullable
    public static Pose poseCurrentFrame() {
        return pose(null, false);
    }

    @Nullable
    private static Pose pose(Entity entity, boolean matchEntity) {
        if (!resolve()) {
            return null;
        }
        try {
            Object frame = currentFrame.invoke(null);
            if (frame == null) {
                return null;
            }
            Object data = frameData.get(frame);
            if (data == null || (matchEntity && getEntity.invoke(data) != entity)) {
                return null;
            }
            Pose pose = new Pose();
            pose.modelPose.set((Matrix4f) frameModelPose.get(frame));
            Matrix4f inversePose = new Matrix4f(pose.modelPose).invert();
            for (int i = 0; i < PARTS; i++) {
                Object piece = wornPiece.invoke(null, frame, FIELDS[i], BONES[i]);
                if (piece == null) {
                    continue;
                }
                Matrix4f[] frames = (Matrix4f[]) pieceFrames.get(piece);
                if (frames == null || frames.length == 0) {
                    continue;
                }
                Matrix4f[] copy = new Matrix4f[frames.length];
                for (int k = 0; k < frames.length; k++) {
                    copy[k] = new Matrix4f(frames[k]);
                }
                pose.frames[i] = copy;
                pose.locals[i] = new Matrix4f(inversePose).mul(copy[0]);
                float[] cuts = (float[]) pieceCuts.get(piece);
                pose.cuts[i] = cuts == null ? null : cuts.clone();
                pose.axes[i] = pieceAxis.getInt(piece);
            }
            return pose;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean resolve() {
        if (resolved) {
            return currentFrame != null;
        }
        resolved = true;
        try {
            Class<?> bendsLayers = Class.forName("goblinbob.mobends.core.client.BendsLayers");
            currentFrame = bendsLayers.getMethod("currentFrame");
            Class<?> frameClass = currentFrame.getReturnType();
            frameData = frameClass.getDeclaredField("data");
            frameData.setAccessible(true);
            frameModelPose = frameClass.getDeclaredField("modelPose");
            frameModelPose.setAccessible(true);
            wornPiece = bendsLayers.getMethod("wornPiece", frameClass, String.class, String.class);
            Class<?> wornPieceClass = wornPiece.getReturnType();
            pieceFrames = wornPieceClass.getDeclaredField("frames");
            pieceFrames.setAccessible(true);
            pieceCuts = wornPieceClass.getDeclaredField("cuts");
            pieceCuts.setAccessible(true);
            pieceAxis = wornPieceClass.getDeclaredField("axis");
            pieceAxis.setAccessible(true);
            getEntity = frameData.getType().getMethod("getEntity");
            return true;
        } catch (Throwable ignored) {
            currentFrame = null;
            return false;
        }
    }

    private MobendsArmorPose() {
    }
}
