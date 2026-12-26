package com.curiats.iramskr.guard.effects;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.curiats.iramskr.Config;
import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.compat.PlayerEquipment;
import com.curiats.iramskr.registry.ModEffects;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PlayerEquipmentEffects {
    private static final Set<UUID> GRANTED_REGENERATION = ConcurrentHashMap.newKeySet();

    private static final UUID HEALTH_BONUS_ID = UUID.fromString("d4c1a8b9-5f6e-4b3a-9c7d-2e1f0a9b8c7d");

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (!Config.EQUIPMENT_EFFECT_IMMUNITY.get()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || !PlayerEquipment.wearingFullSet(player)) {
            return;
        }
        MobEffectInstance instance = event.getEffectInstance();
        if (instance == null) {
            return;
        }
        if (isBlocked(instance)) {
            event.setResult(Event.Result.DENY);
        }
    }

    public static boolean isBlocked(MobEffectInstance instance) {
        MobEffect effect = instance.getEffect();
        if (effect == ModEffects.DOWNED.get()) {
            return false;
        }
        if (effect == ModEffects.BLASPHEMOUS_COMPENSATION.get()) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.MOB_EFFECT.getKey(effect);
        String key = id == null ? "" : id.toString();
        List<? extends String> blocked = Config.EQUIPMENT_BLOCKED_EFFECTS.get();
        for (String entry : blocked) {
            if (entry == null || entry.isBlank()) {
                continue;
            }
            String trimmed = entry.trim();
            if (key.equals(trimmed) || key.startsWith(trimmed + ":") || key.startsWith(trimmed)) {
                return true;
            }
        }
        return !effect.isBeneficial();
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!(event.player instanceof ServerPlayer player)) {
            return;
        }
        UUID id = player.getUUID();
        boolean fullSet = PlayerEquipment.wearingFullSet(player);

        maintainHealthBonus(player, fullSet);
        if (!fullSet) {
            if (GRANTED_REGENERATION.remove(id)) {
                removeGrantedRegeneration(player);
            }
            return;
        }

        float maxHealth = player.getMaxHealth();
        float fraction = maxHealth <= 0.0F ? 1.0F : player.getHealth() / maxHealth;

        if (fraction <= 0.5F) {
            if (player.tickCount % 20 == 0) {
                GRANTED_REGENERATION.add(id);
                MobEffectInstance current = player.getEffect(MobEffects.REGENERATION);
                if (current == null || current.getAmplifier() < 4 || current.getDuration() < 60) {
                    player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 4,
                            true, false, false));
                }
            }
        } else if (GRANTED_REGENERATION.remove(id)) {
            removeGrantedRegeneration(player);
        }

        if (fraction <= 0.3F && player.tickCount % 20 == 0) {
            float target = Math.min(maxHealth, player.getHealth() + maxHealth * 0.08F);
            PlayerEquipment.beginPayment(player);
            try {
                player.setHealth(target);
            } finally {
                PlayerEquipment.endPayment(player);
            }
        }

        if (fraction <= 0.3F) {
            int resistance = fraction <= 0.1F ? 1 : 0;
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, resistance,
                    true, false, false));
        }

        if (fraction <= 0.1F) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 29, true, false, false));
            if (player.invulnerableTime < 100) {
                player.invulnerableTime = 100;
            }
        }
    }

    private static void removeGrantedRegeneration(ServerPlayer player) {
        MobEffectInstance current = player.getEffect(MobEffects.REGENERATION);
        if (current != null && current.isAmbient() && current.getAmplifier() == 4) {
            player.removeEffect(MobEffects.REGENERATION);
        }
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            purgeBlockedEffects(player);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            purgeBlockedEffects(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            purgeBlockedEffects(player);
        }
    }

    private static void purgeBlockedEffects(ServerPlayer player) {
        if (!Config.EQUIPMENT_EFFECT_IMMUNITY.get() || !PlayerEquipment.wearingFullSet(player)
                || player.getActiveEffects().isEmpty()) {
            return;
        }
        for (MobEffectInstance instance : new ArrayList<>(player.getActiveEffects())) {
            if (isBlocked(instance)) {
                player.removeEffect(instance.getEffect());
            }
        }
    }

    private static void maintainHealthBonus(ServerPlayer player, boolean fullSet) {
        AttributeInstance attribute = player.getAttribute(Attributes.MAX_HEALTH);
        if (attribute == null) {
            return;
        }
        boolean present = attribute.getModifier(HEALTH_BONUS_ID) != null;
        if (fullSet && !present) {
            attribute.addPermanentModifier(new AttributeModifier(HEALTH_BONUS_ID, "iramskr:equipment",
                    Config.EQUIPMENT_HEALTH_BONUS.get(), AttributeModifier.Operation.ADDITION));
        } else if (!fullSet && present) {
            attribute.removeModifier(HEALTH_BONUS_ID);
            if (player.getHealth() > player.getMaxHealth()) {
                player.setHealth(player.getMaxHealth());
            }
        }
    }

    private PlayerEquipmentEffects() {
    }
}
