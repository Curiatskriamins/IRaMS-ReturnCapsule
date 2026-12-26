package com.curiats.iramskr.client;

import java.io.InputStream;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.curiats.iramskr.util.PolycrystallineMatrixCore;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

public final class OverlayCoverage {
    private static final int SAMPLE = 32;
    private static final float TOTAL_THRESHOLD = 0.35F;
    private static final float CENTRE_THRESHOLD = 0.30F;
    private static final Map<ResourceLocation, Sample> CACHE = new ConcurrentHashMap<>();
    private static final Set<ResourceLocation> SUPPRESSED = ConcurrentHashMap.newKeySet();

    private static int activeTick = Integer.MIN_VALUE;
    private static boolean active;

    private record Sample(float total, float centre) {
    }

    public static boolean shouldSuppress(ResourceLocation texture, double width, double height) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!shouldSuppressOverlay()) {
            return false;
        }
        if (SUPPRESSED.contains(texture)) {
            return true;
        }
        double screen = (double) minecraft.getWindow().getGuiScaledWidth()
                * minecraft.getWindow().getGuiScaledHeight();
        if (screen <= 0.0D || width * height < screen * 0.25D) {
            return false;
        }
        Sample sample = CACHE.computeIfAbsent(texture, OverlayCoverage::sample);
        boolean suppress = sample != null
                && sample.total() >= TOTAL_THRESHOLD && sample.centre() >= CENTRE_THRESHOLD;
        if (suppress) {
            SUPPRESSED.add(texture);
        }
        return suppress;
    }

    public static boolean shouldSuppressOverlay() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.screen == null && minecraft.player != null && isActive(minecraft);
    }

    private static boolean isActive(Minecraft minecraft) {
        int tick = minecraft.player.tickCount;
        if (tick != activeTick) {
            activeTick = tick;
            active = PolycrystallineMatrixCore.isActive(minecraft.player);
            if (!active) {
                SUPPRESSED.clear();
            }
        }
        return active;
    }

    private static Sample sample(ResourceLocation texture) {
        try (InputStream input = Minecraft.getInstance().getResourceManager()
                .getResource(texture).orElseThrow().open();
             NativeImage image = NativeImage.read(input)) {
            int width = image.getWidth();
            int height = image.getHeight();
            if (width <= 0 || height <= 0) {
                return new Sample(0.0F, 0.0F);
            }
            double totalWeight = 0.0D;
            double totalAlpha = 0.0D;
            double centreWeight = 0.0D;
            double centreAlpha = 0.0D;
            for (int gy = 0; gy < SAMPLE; gy++) {
                int y = Math.min(height - 1, gy * height / SAMPLE);
                for (int gx = 0; gx < SAMPLE; gx++) {
                    int x = Math.min(width - 1, gx * width / SAMPLE);
                    int alpha = (image.getPixelRGBA(x, y) >>> 24) & 0xFF;
                    double nx = (gx + 0.5D) / SAMPLE;
                    double ny = (gy + 0.5D) / SAMPLE;
                    double dx = Math.abs(nx - 0.5D);
                    double dy = Math.abs(ny - 0.5D);
                    double weight = dx <= 0.20D && dy <= 0.20D ? 2.0D
                            : dx <= 0.35D && dy <= 0.35D ? 1.0D : 0.5D;
                    totalWeight += weight;
                    totalAlpha += weight * alpha / 255.0D;
                    if (dx <= 0.20D && dy <= 0.20D) {
                        centreWeight += weight;
                        centreAlpha += weight * alpha / 255.0D;
                    }
                }
            }
            float total = totalWeight <= 0.0D ? 0.0F : (float) (totalAlpha / totalWeight);
            float centre = centreWeight <= 0.0D ? 0.0F : (float) (centreAlpha / centreWeight);
            return new Sample(total, centre);
        } catch (Throwable ignored) {
            return new Sample(0.0F, 0.0F);
        }
    }

    private OverlayCoverage() {
    }
}
