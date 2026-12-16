package com.curiats.iramskr.compat.mobends;

import java.lang.reflect.Method;

import org.joml.Matrix3f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;

public final class MobendsArmorHook {
    private static final ThreadLocal<MobendsArmorHook> ACTIVE = new ThreadLocal<>();

    private MobendsArmorPose.Pose pose;
    private MobendsArmorCapture capture;
    private boolean capturing;
    private float[][] saved;
    private ModelPart[] parts;

    public static MobendsArmorHook active() {
        return ACTIVE.get();
    }

    public static boolean selfRendering(Class<?> modelClass) {
        for (Method method : modelClass.getDeclaredMethods()) {
            Class<?>[] types = method.getParameterTypes();
            if (types.length == 8 && types[0] == PoseStack.class && types[1] == VertexConsumer.class
                    && types[2] == int.class && types[3] == int.class
                    && types[4] == float.class && types[5] == float.class
                    && types[6] == float.class && types[7] == float.class) {
                return true;
            }
        }
        return false;
    }

    public void begin(HumanoidModel<?> model, MobendsArmorPose.Pose pose) {
        this.pose = null;
        this.capture = null;
        this.capturing = false;
        this.saved = null;
        this.parts = null;
        if (model == null || pose == null) {
            return;
        }
        ModelPart[] parts = new ModelPart[]{model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
        float[][] saved = new float[parts.length][];
        for (int i = 0; i < parts.length; i++) {
            if (parts[i] != null) {
                saved[i] = save(parts[i]);
            }
        }
        MobendsArmorCapture capture = new MobendsArmorCapture();
        if (MobendsArmorCapture.begin(capture)) {
            this.capturing = true;
            applyRest(parts);
        } else {
            applyLocals(parts, pose);
            capture = null;
        }
        this.pose = pose;
        this.capture = capture;
        this.saved = saved;
        this.parts = parts;
        ACTIVE.set(this);
    }

    public void beginPartsOnly(HumanoidModel<?> model, MobendsArmorPose.Pose pose) {
        this.pose = null;
        this.capture = null;
        this.capturing = false;
        this.saved = null;
        this.parts = null;
        if (model == null || pose == null) {
            return;
        }
        ModelPart[] parts = new ModelPart[]{model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
        float[][] saved = new float[parts.length][];
        for (int i = 0; i < parts.length; i++) {
            if (parts[i] != null) {
                saved[i] = save(parts[i]);
            }
        }
        applyLocals(parts, pose);
        this.pose = pose;
        this.saved = saved;
        this.parts = parts;
        ACTIVE.set(this);
    }

    public boolean capturing() {
        return capturing;
    }

    public MultiBufferSource captureBuffer() {
        return capturing ? capture : null;
    }

    public void end(MultiBufferSource buffer) {
        if (capturing) {
            capturing = false;
            MobendsArmorCapture.end();
            if (capture != null && pose != null) {
                capture.emit(buffer, pose);
            }
        }
        if (ACTIVE.get() == this) {
            ACTIVE.remove();
        }
        ModelPart[] parts = this.parts;
        float[][] saved = this.saved;
        this.parts = null;
        this.saved = null;
        this.pose = null;
        this.capture = null;
        if (parts == null || saved == null) {
            return;
        }
        for (int i = 0; i < parts.length; i++) {
            if (saved[i] == null || parts[i] == null) {
                continue;
            }
            parts[i].xRot = saved[i][0];
            parts[i].yRot = saved[i][1];
            parts[i].zRot = saved[i][2];
            parts[i].x = saved[i][3];
            parts[i].y = saved[i][4];
            parts[i].z = saved[i][5];
        }
    }

    private static void applyRest(ModelPart[] parts) {
        for (int i = 0; i < parts.length; i++) {
            ModelPart part = parts[i];
            if (part == null) {
                continue;
            }
            part.xRot = 0.0F;
            part.yRot = 0.0F;
            part.zRot = 0.0F;
            part.x = MobendsArmorPose.REST_X[i];
            part.y = MobendsArmorPose.REST_Y[i];
            part.z = 0.0F;
        }
    }

    private static void applyLocals(ModelPart[] parts, MobendsArmorPose.Pose pose) {
        for (int i = 0; i < parts.length; i++) {
            if (parts[i] == null || pose.locals[i] == null) {
                continue;
            }
            Vector3f euler = new Matrix3f().set(pose.locals[i]).getEulerAnglesZYX(new Vector3f());
            parts[i].xRot = euler.x;
            parts[i].yRot = euler.y;
            parts[i].zRot = euler.z;
            parts[i].x = pose.locals[i].m30() * 16.0F;
            parts[i].y = pose.locals[i].m31() * 16.0F;
            parts[i].z = pose.locals[i].m32() * 16.0F;
        }
    }

    private static float[] save(ModelPart part) {
        return new float[]{part.xRot, part.yRot, part.zRot, part.x, part.y, part.z};
    }
}
