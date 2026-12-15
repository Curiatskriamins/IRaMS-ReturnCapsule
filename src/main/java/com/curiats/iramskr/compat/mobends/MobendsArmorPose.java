package com.curiats.iramskr.compat.mobends;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import javax.annotation.Nullable;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.minecraft.world.entity.Entity;

public final class MobendsArmorPose {
    private static final String[] BONES = {"head", "body", "rightArm", "leftArm", "rightLeg", "leftLeg"};

    private static boolean resolved;
    private static Method currentFrame;
    private static Field frameData;
    private static Method armourFrame;
    private static Method getEntity;
    private static Method getPart;
    private static Field partRotation;
    private static Method getSmooth;
    private static Field quatX;
    private static Field quatY;
    private static Field quatZ;
    private static Field quatW;

    @Nullable
    public static float[][] rotations() {
        if (!resolve()) {
            return null;
        }
        try {
            Object frame = currentFrame.invoke(null);
            if (frame == null) {
                return null;
            }
            Object data = frameData.get(frame);
            if (data == null) {
                return null;
            }
            Entity entity = (Entity) getEntity.invoke(data);
            if (entity == null || armourFrame.invoke(null, entity) == null) {
                return null;
            }
            float[][] result = new float[BONES.length][];
            for (int i = 0; i < BONES.length; i++) {
                Object part = getPart.invoke(data, BONES[i]);
                if (part == null) {
                    continue;
                }
                Object rotation = partRotation.get(part);
                if (rotation == null) {
                    continue;
                }
                Object q = getSmooth.invoke(rotation);
                Quaternionf quat = new Quaternionf(
                        quatX.getFloat(q), quatY.getFloat(q), quatZ.getFloat(q), quatW.getFloat(q));
                Vector3f euler = new Matrix3f().rotation(quat).getEulerAnglesZYX(new Vector3f());
                result[i] = new float[]{euler.x, euler.y, euler.z};
            }
            return result;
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
            Class<?> dataClass = frameData.getType();
            armourFrame = bendsLayers.getMethod("armourFrame", Entity.class);
            getEntity = dataClass.getMethod("getEntity");
            getPart = dataClass.getMethod("getPart", String.class);
            partRotation = getPart.getReturnType().getField("rotation");
            getSmooth = partRotation.getType().getMethod("getSmooth");
            Class<?> quatClass = getSmooth.getReturnType();
            quatX = quatClass.getField("x");
            quatY = quatClass.getField("y");
            quatZ = quatClass.getField("z");
            quatW = quatClass.getField("w");
            return true;
        } catch (Throwable ignored) {
            currentFrame = null;
            return false;
        }
    }

    private MobendsArmorPose() {
    }
}
