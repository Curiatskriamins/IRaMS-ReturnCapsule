package com.curiats.returncapsule.mixin.guard;

import com.curiats.returncapsule.event.InhibitorRemains;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class FrozenMobAnimationMixin {

    @Shadow
    public int swingTime;

    @Shadow
    public float attackAnim;

    @Shadow
    public float oAttackAnim;

    @Inject(method = "tick", at = @At("RETURN"))
    private void returncapsule$freezeAnimation(CallbackInfo info) {
        if (!((Object) this instanceof Mob mob) || !InhibitorRemains.isFrozen(mob)) {
            return;
        }
        this.swingTime = 0;
        this.attackAnim = 0.0F;
        this.oAttackAnim = 0.0F;
        mob.walkAnimation.setSpeed(0.0F);
    }
}
