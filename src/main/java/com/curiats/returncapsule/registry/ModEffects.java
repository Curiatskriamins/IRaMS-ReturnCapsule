package com.curiats.returncapsule.registry;

import com.curiats.returncapsule.Config;
import com.curiats.returncapsule.ReturnCapsuleMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.UUID;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ReturnCapsuleMod.MODID);

    public static final RegistryObject<MobEffect> SHAKE =
            EFFECTS.register("shake", () -> new MobEffect(MobEffectCategory.NEUTRAL, 0xFFFFFF) {
            });

    public static final RegistryObject<MobEffect> SHOCK =
            EFFECTS.register("shock", () -> new MobEffect(MobEffectCategory.HARMFUL, 0xAA0000) {
            });

    /** Marks a set wearer who was stopped at death and is now downed instead of dead. */
    public static final RegistryObject<MobEffect> DOWNED =
            EFFECTS.register("downed", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x550000) {
            });

    /** Armour and damage reduction stop working; all incoming damage is true damage and healing is refused. */
    public static final RegistryObject<MobEffect> STRUCTURAL_CORROSION =
            EFFECTS.register("structural_corrosion", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x3FA9A0) {
            });

    /** Marks a mob that attacked a set wearer while the damage accounting was broken. */
    public static final RegistryObject<MobEffect> STANDARD_LOCK =
            EFFECTS.register("standard_lock", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x8B0000) {
            });

    /** Marker used by the inhibitor accessory; its event class enforces and releases the AI freeze. */
    public static final RegistryObject<MobEffect> INHIBITED =
            EFFECTS.register("inhibited", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x8A0303) {
            });

    /** Activations counted on a target, used by the pursuit drain threshold. */
    public static final String TAG_PURSUIT_ACTIVATIONS = "returncapsule_pursuit_activations";

    private static final String TAG_DRAINED = "returncapsule_pursuit_drained";

    private static final UUID DRAIN_ID = UUID.fromString("c3b8f5e1-6a2d-4b9f-8e7a-1d4c5b6a7f80");

    /**
     * The blade's pursuit, modelled on the mimic armory's red mark: a per tick write that clears invulnerability frames
     * before every instance and falls back to a direct health write when the hit is dropped anyway.
     */
    public static final float PURSUIT_TICK_DAMAGE = 3.0F;

    /** How long one swing keeps chasing, in ticks. */
    public static final int PURSUIT_DURATION_TICKS = 60;

    /** Only targets above this max health are pursued. */
    public static final double PURSUIT_MIN_HEALTH = 150.0D;

    public static final RegistryObject<MobEffect> PURSUIT =
            EFFECTS.register("pursuit", () -> new MobEffect(MobEffectCategory.HARMFUL, 0xB31414) {
                @Override
                public boolean isDurationEffectTick(int duration, int amplifier) {
                    return true;
                }

                @Override
                public void applyEffectTick(LivingEntity entity, int amplifier) {
                    if (entity.level().isClientSide || entity.isDeadOrDying()) {
                        return;
                    }
                    if (entity.getMaxHealth() <= PURSUIT_MIN_HEALTH) {
                        return;
                    }
                    // Same shape as the mimic armory's gaping effect: a small magic hit every tick. Magic is what makes
                    // it slip past SRP's damage cap and adaptation, and a small per tick value is what keeps each tick
                    // under that cap instead of losing the excess.
                    float damage = PURSUIT_TICK_DAMAGE;
                    entity.invulnerableTime = 0;
                    float before = entity.getHealth();
                    net.minecraft.world.damagesource.DamageSource source = entity.damageSources().magic();
                    entity.hurt(source, damage);
                    if (entity.getHealth() >= before) {
                        entity.setHealth(Math.max(0.0F, before - damage));
                    }
                    int activations = entity.getPersistentData().getInt(TAG_PURSUIT_ACTIVATIONS);
                    int drain = Config.pursuitDrainPerTick();
                    if (activations >= Config.pursuitDrainAfter() && drain > 0) {
                        drainMaxHealth(entity, drain);
                    }
                }
            });

    private static void drainMaxHealth(LivingEntity entity, int amount) {
        AttributeInstance maxHealth = entity.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null) {
            return;
        }
        float drain = Math.min(amount, entity.getMaxHealth() - 1.0F);
        if (drain <= 0.0F) {
            return;
        }
        CompoundTag data = entity.getPersistentData();
        double total = data.getDouble(TAG_DRAINED) + drain;
        data.putDouble(TAG_DRAINED, total);
        maxHealth.removeModifier(DRAIN_ID);
        maxHealth.addPermanentModifier(new AttributeModifier(DRAIN_ID, "returncapsule:pursuit_drain",
                -total, AttributeModifier.Operation.ADDITION));
        if (entity.getHealth() > entity.getMaxHealth()) {
            entity.setHealth(entity.getMaxHealth());
        }
    }

    private ModEffects() {
    }
}
