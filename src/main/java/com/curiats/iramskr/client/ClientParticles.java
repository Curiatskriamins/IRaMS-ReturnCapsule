package com.curiats.iramskr.client;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.registry.ModParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD,
        value = Dist.CLIENT)
public final class ClientParticles {
    public static SpriteSet spikeSprites;

    @SubscribeEvent
    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.SPIKE.get(), spriteSet -> {
            spikeSprites = spriteSet;
            return (type, level, x, y, z, xSpeed, ySpeed, zSpeed) ->
                    new BasicSpike(level, x, y, z, spriteSet);
        });
        event.registerSpriteSet(ModParticles.STIGMATA_TOTEM_BURST.get(), spriteSet ->
                (type, level, x, y, z, xSpeed, ySpeed, zSpeed) ->
                        new StigmataTotemParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, spriteSet));
        event.registerSpriteSet(ModParticles.STIGMATA_TOTEM_LOOP.get(), spriteSet ->
                (type, level, x, y, z, xSpeed, ySpeed, zSpeed) ->
                        new StigmataTotemLoopParticle(level, x, y, z,
                                xSpeed, ySpeed, zSpeed, spriteSet));
    }

    private static final class BasicSpike extends TextureSheetParticle {
        private BasicSpike(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
            super(level, x, y, z);
            this.setSprite(sprites.get(level.getRandom()));
            this.setLifetime(12);
            this.quadSize = 0.16F;
            this.gravity = 0.0F;
            this.hasPhysics = false;
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
    }

    private ClientParticles() {
    }
}
