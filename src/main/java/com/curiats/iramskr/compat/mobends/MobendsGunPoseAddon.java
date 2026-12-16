package com.curiats.iramskr.compat.mobends;

import com.curiats.iramskr.compat.leaningornot.LeaningOrNotState;
import com.curiats.iramskr.compat.tacz.TaczRifles;
import goblinbob.mobends.core.addon.AddonAnimationRegistry;
import goblinbob.mobends.core.addon.IAddon;
import goblinbob.mobends.core.addon.MoBendsAddon;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

@MoBendsAddon
public final class MobendsGunPoseAddon implements IAddon {
    public MobendsGunPoseAddon() {
    }

    @Override
    public void registerContent(AddonAnimationRegistry registry) {
        registry.registerEntityBooleanReader("is_gun", LivingEntity.class,
                (LivingEntity entity) -> TaczRifles.isGun(entity.getMainHandItem())
                        || TaczRifles.isGun(entity.getOffhandItem()));
        registry.registerEntityBooleanReader("leaning", Player.class, LeaningOrNotState::isLeaning);
        registry.registerEntityBooleanReader("armed", LivingEntity.class,
                (LivingEntity entity) -> !entity.getMainHandItem().isEmpty());
        registry.registerEntityBooleanReader("aiming", LivingEntity.class,
                (LivingEntity entity) -> entity instanceof com.curiats.iramskr.entity.humanoid.NeutralHumanoid humanoid
                        && humanoid.aimingGun());
        registry.registerEntityBooleanReader("attack_alternate", LivingEntity.class,
                (LivingEntity entity) -> entity instanceof com.curiats.iramskr.entity.humanoid.NeutralHumanoid humanoid
                        && humanoid.attackSequence() % 2 != 0);
        registry.registerEntityFloatReader("attack_frame", LivingEntity.class,
                (LivingEntity entity) -> entity instanceof com.curiats.iramskr.entity.humanoid.NeutralHumanoid humanoid
                        ? humanoid.attackFrame()
                        : 0.0D);
    }

    @Override
    public String getDisplayName() {
        return "IRaMS Return Capsule";
    }
}
