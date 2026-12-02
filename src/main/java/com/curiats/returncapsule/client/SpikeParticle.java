package com.curiats.returncapsule.client;

import com.curiats.returncapsule.registry.ModEffects;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class SpikeParticle extends TextureSheetParticle {
    private final int targetId;
    private final double baseAngle;
    private final double radius;
    private final double phase;

    public SpikeParticle(ClientLevel level, double x, double y, double z, int targetId,
            double baseAngle, SpriteSet sprites) {
        super(level, x, y, z);
        this.targetId = targetId;
        this.baseAngle = baseAngle;
        this.radius = 0.55D + this.random.nextDouble() * 0.25D;
        this.phase = this.random.nextDouble() * Math.PI * 2.0D;
        this.setSprite(sprites.get(this.random));
        this.setLifetime(20000);
        this.gravity = 0.0F;
        this.hasPhysics = true;
        this.quadSize = 0.18F;
        this.xd = 0.0D;
        this.yd = 0.0D;
        this.zd = 0.0D;
    }

    @Override
    public void tick() {
        Entity entity = this.level.getEntity(this.targetId);
        if (!(entity instanceof LivingEntity living) || !living.isAlive()
                || !living.hasEffect(ModEffects.INHIBITED.get())) {
            this.remove();
            return;
        }
        double t = this.age * 0.045D + this.phase;
        double angle = this.baseAngle + Math.sin(t * 0.8D) * 0.55D + this.age * 0.004D;
        double r = this.radius + Math.sin(t * 1.4D) * 0.12D;
        double tx = living.getX() + Math.cos(angle) * r;
        double ty = living.getY() + living.getBbHeight() * 0.55D + Math.sin(t * 1.9D) * 0.16D;
        double tz = living.getZ() + Math.sin(angle) * r;

        double dx = tx - this.x;
        double dy = ty - this.y;
        double dz = tz - this.z;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double speed = Math.min(0.22D, 0.06D + distance * 0.04D);
        if (distance > 0.001D) {
            this.xd = dx / distance * speed;
            this.yd = dy / distance * speed;
            this.zd = dz / distance * speed;
        }
        super.tick();
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
