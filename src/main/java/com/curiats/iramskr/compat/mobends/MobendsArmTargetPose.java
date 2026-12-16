package com.curiats.iramskr.compat.mobends;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

import org.joml.Quaternionf;

import com.curiats.iramskr.compat.tacz.TaczRifles;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

public final class MobendsArmTargetPose {
    private static Field quatX;
    private static Field quatY;
    private static Field quatZ;
    private static Field quatW;
    private static boolean resolved;

    private static boolean firstToThirdResolved;
    private static Field solvedField;
    private static Method lrId;

    public static void apply(Object data, HumanoidModel<?> model) {
        if (data == null || model == null || !ModList.get().isLoaded("tacz_first_to_third")) {
            return;
        }
        try {
            if (!resolve()) {
                return;
            }
            Object entity = data.getClass().getMethod("getEntity").invoke(data);
            if (!(entity instanceof Player player) || !animating(player)) {
                return;
            }
            Quaternionf root = smoothRotation(field(data, "root").get(data));
            Quaternionf center = smoothRotation(field(data, "center").get(data));
            Object body = data.getClass().getMethod("getPart", String.class).invoke(data, "body");
            Quaternionf bodyRotation = smoothRotation(body);
            if (root == null || center == null || bodyRotation == null) {
                return;
            }
            Quaternionf parent = new Quaternionf(root).mul(center).mul(bodyRotation);
            Quaternionf inverse = new Quaternionf(parent).conjugate();
            applyArm(data, model.rightArm, "rightArm", inverse);
            applyArm(data, model.leftArm, "leftArm", inverse);
        } catch (Throwable ignored) {
        }
    }

    private static boolean animating(Player player) throws Exception {
        if (!firstToThirdResolved) {
            firstToThirdResolved = true;
            try {
                Class<?> replay = Class.forName("com.raiiiden.taczfirsttothird.client.render.GunReplay");
                solvedField = replay.getDeclaredField("SOLVED");
                solvedField.setAccessible(true);
            } catch (Throwable ignored) {
                solvedField = null;
            }
            try {
                Class<?> compat = Class.forName("com.raiiiden.taczfirsttothird.compat.LrTacticalCompat");
                lrId = compat.getMethod("id", ItemStack.class);
            } catch (Throwable ignored) {
                lrId = null;
            }
        }
        if (solvedField != null) {
            Object map = solvedField.get(null);
            if (map instanceof Map<?, ?> solved && solved.containsKey(player.getUUID())) {
                return true;
            }
        }
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        if (TaczRifles.isGun(main) || TaczRifles.isGun(off)) {
            return true;
        }
        return lrItem(main) || lrItem(off);
    }

    private static boolean lrItem(ItemStack stack) {
        if (lrId == null || stack.isEmpty()) {
            return false;
        }
        try {
            return lrId.invoke(null, stack) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void applyArm(Object data, ModelPart part, String bone, Quaternionf parentInverse) throws Exception {
        if (part == null) {
            return;
        }
        Object transform = data.getClass().getMethod("getPart", String.class).invoke(data, bone);
        if (transform == null) {
            return;
        }
        Quaternionf arm = new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot);
        Quaternionf local = new Quaternionf(parentInverse).mul(arm);
        Object rotation = field(transform, "rotation").get(transform);
        Object smooth = rotation.getClass().getMethod("getSmooth").invoke(rotation);
        quatX.setFloat(smooth, local.x);
        quatY.setFloat(smooth, local.y);
        quatZ.setFloat(smooth, local.z);
        quatW.setFloat(smooth, local.w);
    }

    private static Quaternionf smoothRotation(Object bone) throws Exception {
        if (bone == null) {
            return null;
        }
        Object rotation = field(bone, "rotation").get(bone);
        if (rotation == null) {
            return null;
        }
        Object q = rotation.getClass().getMethod("getSmooth").invoke(rotation);
        return new Quaternionf(quatX.getFloat(q), quatY.getFloat(q), quatZ.getFloat(q), quatW.getFloat(q));
    }

    private static Field field(Object holder, String name) throws NoSuchFieldException {
        Field value = holder.getClass().getField(name);
        value.setAccessible(true);
        return value;
    }

    private static boolean resolve() {
        if (resolved) {
            return quatX != null;
        }
        resolved = true;
        try {
            Class<?> quat = Class.forName("goblinbob.mobends.core.math.Quaternion");
            quatX = quat.getField("x");
            quatY = quat.getField("y");
            quatZ = quat.getField("z");
            quatW = quat.getField("w");
            quatX.setAccessible(true);
            quatY.setAccessible(true);
            quatZ.setAccessible(true);
            quatW.setAccessible(true);
            return true;
        } catch (Throwable ignored) {
            quatX = null;
            return false;
        }
    }

    private MobendsArmTargetPose() {
    }
}
