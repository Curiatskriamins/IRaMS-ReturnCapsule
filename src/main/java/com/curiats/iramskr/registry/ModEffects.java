package com.curiats.iramskr.registry;

import java.util.UUID;

import com.curiats.iramskr.IramskrMod;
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

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, IramskrMod.MODID);

    public static final RegistryObject<MobEffect> SHAKE =
            EFFECTS.register("shake", () -> new MobEffect(MobEffectCategory.NEUTRAL, 0xFFFFFF) {
            });

    public static final RegistryObject<MobEffect> SHOCK =
            EFFECTS.register("shock", () -> new MobEffect(MobEffectCategory.HARMFUL, 0xAA0000) {
            });

    public static final RegistryObject<MobEffect> DOWNED =
            EFFECTS.register("downed", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x550000) {
            });

    public static final RegistryObject<MobEffect> STRUCTURAL_CORROSION =
            EFFECTS.register("structural_corrosion", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x3FA9A0) {
            });

    public static final RegistryObject<MobEffect> STANDARD_LOCK =
            EFFECTS.register("standard_lock", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x8B0000) {
            });

    public static final RegistryObject<MobEffect> INHIBITED =
            EFFECTS.register("inhibited", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x8A0303) {
            });

    public static final RegistryObject<MobEffect> BLASPHEMOUS_COMPENSATION =
            EFFECTS.register("blasphemous_compensation", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x8B0000) {
            });

    public static final RegistryObject<MobEffect> ORDER_MARK =
            EFFECTS.register("order_mark", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x2FD3F0) {
            });

    public static final RegistryObject<MobEffect> ORDER_MARK_VISUAL =
            EFFECTS.register("order_mark_visual", () -> new MobEffect(MobEffectCategory.NEUTRAL, 0x2FD3F0) {
            });

    public static final String TAG_PURSUIT_ACTIVATIONS = "iramskr_pursuit_activations";

    public static final String TAG_PURSUIT_OWNER = "iramskr_pursuit_owner";

    public static final String TAG_PURSUIT_UNTIL = "iramskr_pursuit_until";

    private static final String TAG_DRAINED = "iramskr_pursuit_drained";

    private static final UUID DRAIN_ID = UUID.fromString("c3b8f5e1-6a2d-4b9f-8e7a-1d4c5b6a7f80");

    public static final float PURSUIT_TICK_DAMAGE = 3.0F;

    public static final int PURSUIT_DURATION_TICKS = 60;

    public static final double PURSUIT_MIN_HEALTH = 150.0D;

    public static final RegistryObject<MobEffect> PURSUIT =
            EFFECTS.register("pursuit", () -> new MobEffect(MobEffectCategory.HARMFUL, 0xB31414) {
            });

    public static void drainPursuitMaxHealth(LivingEntity entity, int amount) {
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
        maxHealth.addPermanentModifier(new AttributeModifier(DRAIN_ID, "iramskr:pursuit_drain",
                -total, AttributeModifier.Operation.ADDITION));
        if (entity.getHealth() > entity.getMaxHealth()) {
            entity.setHealth(entity.getMaxHealth());
        }
    }

    private ModEffects() {
    }
}
