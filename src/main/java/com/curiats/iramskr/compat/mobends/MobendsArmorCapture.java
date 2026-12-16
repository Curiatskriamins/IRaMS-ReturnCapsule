package com.curiats.iramskr.compat.mobends;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

public final class MobendsArmorCapture implements MultiBufferSource {
    private static boolean resolved;
    private static Method push;
    private static Method pop;

    private final Map<RenderType, Batch> batches = new LinkedHashMap<>();

    public static boolean available() {
        return resolve();
    }

    public static boolean begin(MobendsArmorCapture capture) {
        if (!resolve()) {
            return false;
        }
        try {
            push.invoke(null, capture);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static void end() {
        if (pop == null) {
            return;
        }
        try {
            pop.invoke(null);
        } catch (Throwable ignored) {
        }
    }

    private static boolean resolve() {
        if (resolved) {
            return push != null;
        }
        resolved = true;
        try {
            Class<?> buffers = Class.forName("com.raiiiden.packengine.client.armor.ArmorLayerBuffers");
            push = buffers.getMethod("push", MultiBufferSource.class);
            pop = buffers.getMethod("pop");
            return true;
        } catch (Throwable ignored) {
            push = null;
            return false;
        }
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return batches.computeIfAbsent(type, Batch::new).consumer;
    }

    public void emit(MultiBufferSource target, MobendsArmorPose.Pose pose) {
        if (pose == null || target == null) {
            return;
        }
        Matrix4f modelPose = pose.modelPose;
        Matrix4f inversePose = new Matrix4f(modelPose).invert();
        Matrix4f[][] bent = new Matrix4f[MobendsArmorPose.PARTS][];
        Matrix3f[][] normalMatrices = new Matrix3f[MobendsArmorPose.PARTS][];
        Matrix3f poseRotation = new Matrix3f(modelPose);
        Matrix3f inverseRotation = new Matrix3f(poseRotation).invert();
        for (int p = 0; p < MobendsArmorPose.PARTS; p++) {
            if (pose.frames[p] == null) {
                continue;
            }
            bent[p] = new Matrix4f[pose.frames[p].length];
            normalMatrices[p] = new Matrix3f[pose.frames[p].length];
            for (int k = 0; k < pose.frames[p].length; k++) {
                bent[p][k] = new Matrix4f(inversePose).mul(pose.frames[p][k]);
                normalMatrices[p][k] = new Matrix3f(poseRotation).mul(new Matrix3f(bent[p][k])).mul(inverseRotation);
            }
        }
        Vector3f pivot = new Vector3f();
        for (Batch batch : batches.values()) {
            if (batch.vertices.isEmpty()) {
                continue;
            }
            VertexConsumer out = target.getBuffer(batch.type);
            for (Vertex v : batch.vertices) {
                Vector3f local = inversePose.transformPosition(v.x, v.y, v.z, new Vector3f());
                int part = v.part >= 0 ? v.part : classify(local);
                if (part < 0 || bent[part] == null) {
                    part = 1;
                }
                pivot.set(MobendsArmorPose.REST_X[part], MobendsArmorPose.REST_Y[part], 0.0F).mul(0.0625F);
                Vector3f relative = local.sub(pivot, new Vector3f());
                int segment = 0;
                if (pose.cuts[part] != null && bent[part].length > 1) {
                    float coordinate = coordinate(pose.axes[part], relative);
                    for (int k = 0; k < pose.cuts[part].length && k < bent[part].length - 1; k++) {
                        if (coordinate > pose.cuts[part][k]) {
                            segment = k + 1;
                        }
                    }
                }
                Vector3f bentLocal = bent[part][segment].transformPosition(relative, new Vector3f());
                Vector3f world = modelPose.transformPosition(bentLocal, new Vector3f());
                float nx = v.nx;
                float ny = v.ny;
                float nz = v.nz;
                if (v.hasNormal) {
                    Vector3f normal = normalMatrices[part][segment].transform(new Vector3f(nx, ny, nz));
                    if (normal.lengthSquared() > 1.0E-8F) {
                        normal.normalize();
                    }
                    nx = normal.x;
                    ny = normal.y;
                    nz = normal.z;
                }
                emit(out, v, world.x, world.y, world.z, nx, ny, nz);
            }
        }
    }

    private static void emit(VertexConsumer out, Vertex v, float x, float y, float z, float nx, float ny, float nz) {
        out.vertex(x, y, z).color(v.r, v.g, v.b, v.a).uv(v.u, v.v)
                .overlayCoords(v.overlayU, v.overlayV).uv2(v.lightU, v.lightV);
        if (v.hasNormal) {
            out.normal(nx, ny, nz);
        }
        out.endVertex();
    }

    private static float coordinate(int axis, Vector3f v) {
        if (axis == 0) {
            return v.x;
        }
        if (axis == 2) {
            return v.z;
        }
        return v.y;
    }

    private static final float[][] BOX_MIN = {
            {-0.28F, -0.54F, -0.28F},
            {-0.28F, -0.03F, -0.15F},
            {-0.53F, -0.04F, -0.15F},
            {0.25F, -0.04F, -0.15F},
            {-0.27F, 0.72F, -0.15F},
            {-0.03F, 0.72F, -0.15F}
    };
    private static final float[][] BOX_MAX = {
            {0.28F, 0.03F, 0.28F},
            {0.28F, 0.78F, 0.15F},
            {-0.25F, 0.78F, 0.15F},
            {0.53F, 0.78F, 0.15F},
            {0.03F, 1.53F, 0.15F},
            {0.27F, 1.53F, 0.15F}
    };

    private static int classify(Vector3f v) {
        int best = -1;
        float bestDistance = Float.MAX_VALUE;
        for (int i = 0; i < MobendsArmorPose.PARTS; i++) {
            float dx = distance(v.x, BOX_MIN[i][0], BOX_MAX[i][0]);
            float dy = distance(v.y, BOX_MIN[i][1], BOX_MAX[i][1]);
            float dz = distance(v.z, BOX_MIN[i][2], BOX_MAX[i][2]);
            float d = dx * dx + dy * dy + dz * dz;
            if (d < bestDistance) {
                bestDistance = d;
                best = i;
            }
        }
        return best;
    }

    private static float distance(float value, float min, float max) {
        if (value < min) {
            return min - value;
        }
        if (value > max) {
            return value - max;
        }
        return 0.0F;
    }

    private static final class Batch {
        final RenderType type;
        final List<Vertex> vertices = new ArrayList<>();
        final VertexConsumer consumer = new CaptureConsumer(this);

        Batch(RenderType type) {
            this.type = type;
        }
    }

    private static final class Vertex {
        float x;
        float y;
        float z;
        float u;
        float v;
        float nx;
        float ny;
        float nz;
        int r = 255;
        int g = 255;
        int b = 255;
        int a = 255;
        int overlayU;
        int overlayV;
        int lightU;
        int lightV;
        boolean hasNormal;
        int part = -1;
    }

    private static final class CaptureConsumer implements VertexConsumer {
        private final Batch batch;
        private int defaultR = 255;
        private int defaultG = 255;
        private int defaultB = 255;
        private int defaultA = 255;
        private Vertex current = new Vertex();

        CaptureConsumer(Batch batch) {
            this.batch = batch;
        }

        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            current = new Vertex();
            current.r = defaultR;
            current.g = defaultG;
            current.b = defaultB;
            current.a = defaultA;
            current.x = (float) x;
            current.y = (float) y;
            current.z = (float) z;
            current.part = com.curiats.iramskr.compat.packengine.PackEngineBoneTracker.currentPart();
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            current.r = red;
            current.g = green;
            current.b = blue;
            current.a = alpha;
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            current.u = u;
            current.v = v;
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            current.overlayU = u;
            current.overlayV = v;
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            current.lightU = u;
            current.lightV = v;
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            current.nx = x;
            current.ny = y;
            current.nz = z;
            current.hasNormal = true;
            return this;
        }

        @Override
        public void endVertex() {
            batch.vertices.add(current);
        }

        @Override
        public void defaultColor(int red, int green, int blue, int alpha) {
            defaultR = red;
            defaultG = green;
            defaultB = blue;
            defaultA = alpha;
        }

        @Override
        public void unsetDefaultColor() {
            defaultR = 255;
            defaultG = 255;
            defaultB = 255;
            defaultA = 255;
        }
    }

    public MobendsArmorCapture() {
    }
}
