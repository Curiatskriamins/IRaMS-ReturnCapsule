package com.curiats.returncapsule.mixin.guard;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntity.class)
public interface LivingEntityLootAccessor {
    @Invoker("dropAllDeathLoot")
    void returncapsule$dropAllDeathLoot(DamageSource source);

    @Invoker("dropExperience")
    void returncapsule$dropExperience();
}
