package com.curiats.returncapsule.event;

import com.curiats.returncapsule.Config;
import com.curiats.returncapsule.ReturnCapsuleMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Spore Nightmare's panic effect throws the item being used. With an arming storage anchor we cancel the use before
 * that handler runs, which stops both the use and the drop without touching the addon's code.
 */
@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PanicGuard {

    private static final ResourceLocation PANICKING = new ResourceLocation("spore_nightmare", "panicking");

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUseStart(LivingEntityUseItemEvent.Start event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.isCanceled()) {
            return;
        }
        MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(PANICKING);
        if (effect == null || !player.hasEffect(effect) || !ForcedDisplacementGuard.hasGuard(player)) {
            return;
        }
        MobEffectInstance instance = player.getEffect(effect);
        // The addon only drops items at amplifier 1 and above.
        if (instance != null && instance.getAmplifier() >= 1) {
            event.setCanceled(true);
        }
    }

    private PanicGuard() {
    }
}
