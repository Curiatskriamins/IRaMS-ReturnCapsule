package com.curiats.returncapsule.mixin.guard;

import com.curiats.returncapsule.event.InhibitorRemains;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Freezes the swing animation of inhibited mobs.
 *
 * The animation counters are read and written through the entity reference instead of
 * @Shadow fields: the annotation processor emitted no field mappings for them, so a
 * shadowed field caused a boot crash ("@Shadow field swingTime was not located").
 */
@Mixin(LivingEntity.class)
public abstract class FrozenMobAnimationMixin {
    @Inject(method = "tick", at = @At("RETURN"))
    private void returncapsule$freezeAnimation(CallbackInfo info) {
        if (!((Object) this instanceof Mob mob) || !InhibitorRemains.isFrozen(mob)) {
            return;
        }
        LivingEntity living = (LivingEntity) (Object) this;
        living.swingTime = 0;
        living.attackAnim = 0.0F;
        living.oAttackAnim = 0.0F;
        living.walkAnimation.setSpeed(0.0F);
    }
}
