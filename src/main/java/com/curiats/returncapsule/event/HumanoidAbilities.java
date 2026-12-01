package com.curiats.returncapsule.event;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.entity.humanoid.NeutralHumanoid;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The base humanoid carries the same defensive kit as the standard storage anchor and inhibitor remains:
 * the anchor field is projected by {@link com.curiats.returncapsule.util.AnchorField}, and this class adds the
 * inhibitor's suppression/freeze response when the humanoid is hit by a hostile living entity.
 */
@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HumanoidAbilities {

    private static final double TRIGGER_CHANCE = 0.10D;

    private static final int DURATION = 200;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof NeutralHumanoid humanoid)
                || humanoid.level().isClientSide() || event.getAmount() <= 0.0F) {
            return;
        }
        Entity source = event.getSource().getEntity();
        if (!(source instanceof LivingEntity attacker) || attacker instanceof Player
                || attacker == humanoid || !attacker.isAlive()) {
            return;
        }
        if (humanoid.getRandom().nextDouble() >= TRIGGER_CHANCE) {
            return;
        }
        float maxHealth = Math.max(1.0F, humanoid.getMaxHealth());
        int weakness = (int) Math.ceil(event.getAmount() * 5.0F / maxHealth);
        attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, DURATION,
                Math.max(0, weakness - 1), false, false, false));
        double speed = Math.max(1.0E-4D, humanoid.getAttributeValue(Attributes.MOVEMENT_SPEED));
        int slow = Math.max(1, (int) Math.floor((attacker.getAttributeValue(Attributes.MOVEMENT_SPEED) / speed) / 2.0D));
        attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DURATION,
                Math.max(0, slow - 1), false, false, false));
        InhibitorRemains.applyFreeze(attacker, Math.min(100, 20 + (int) (event.getAmount() * 2.0F)));
    }

    private HumanoidAbilities() {
    }
}
