package com.curiats.iramskr.client;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class LegacyOrderMarkContext {
    private static final ThreadLocal<LegacyOrderMarkContext> CURRENT = new ThreadLocal<>();

    private final LegacyOrderMarkContext previous;
    private final LivingEntity living;
    private final MultiBufferSource buffers;
    private final float partialTicks;

    private LegacyOrderMarkContext(LegacyOrderMarkContext previous, LivingEntity living,
                                   MultiBufferSource buffers, float partialTicks) {
        this.previous = previous;
        this.living = living;
        this.buffers = buffers;
        this.partialTicks = partialTicks;
    }

    public static void enter(Entity entity, MultiBufferSource buffers, float partialTicks) {
        LivingEntity living = entity instanceof LivingEntity candidate
                && !candidate.isInvisible()
                && OrderMarkRender.isMarked(candidate) ? candidate : null;
        CURRENT.set(new LegacyOrderMarkContext(CURRENT.get(), living, buffers, partialTicks));
    }

    public static void exit() {
        LegacyOrderMarkContext current = CURRENT.get();
        if (current == null) {
            return;
        }
        if (current.previous == null) {
            CURRENT.remove();
        } else {
            CURRENT.set(current.previous);
        }
    }

    public static LegacyOrderMarkContext current() {
        return CURRENT.get();
    }

    public boolean isActive() {
        return this.living != null;
    }

    public LivingEntity living() {
        return this.living;
    }

    public MultiBufferSource buffers() {
        return this.buffers;
    }

    public float partialTicks() {
        return this.partialTicks;
    }

}
