package com.curiats.iramskr.registry;

import com.curiats.iramskr.IramskrMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, IramskrMod.MODID);

    public static final RegistryObject<SimpleParticleType> SPIKE =
            PARTICLES.register("spike", () -> new SimpleParticleType(false));

    public static final RegistryObject<SimpleParticleType> STIGMATA_TOTEM_BURST =
            PARTICLES.register("stigmata_totem_burst", () -> new SimpleParticleType(false));

    public static final RegistryObject<SimpleParticleType> STIGMATA_TOTEM_LOOP =
            PARTICLES.register("stigmata_totem_loop", () -> new SimpleParticleType(false));

    private ModParticles() {
    }
}
