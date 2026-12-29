package com.curiats.iramskr.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;

public final class StigmataTotemLoopParticle extends TextureSheetParticle {
    private static final int FRAME_COUNT = 6;
    private static final int TICKS_PER_FRAME = 5;

    private final SpriteSet sprites;
    private int frame = -1;

    public StigmataTotemLoopParticle(ClientLevel level, double x, double y, double z,
                                     double xSpeed, double ySpeed, double zSpeed, SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.friction = 0.97F;
        this.gravity = 0.08F;
        this.xd = xSpeed;
        this.yd = ySpeed;
        this.zd = zSpeed;
        this.hasPhysics = false;
        this.quadSize *= 1.0F;
        this.lifetime = FRAME_COUNT * TICKS_PER_FRAME;
        this.setFrame(0);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.removed) {
            this.setFrame(Math.min(FRAME_COUNT - 1, this.age / TICKS_PER_FRAME));
        }
    }

    private void setFrame(int index) {
        if (index == this.frame) {
            return;
        }
        this.frame = index;
        this.setSprite(this.sprites.get(index, FRAME_COUNT - 1));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
