package com.curiats.iramskr.event;
import com.curiats.iramskr.guard.position.ForcedDisplacementGuard;


import com.curiats.iramskr.Config;
import com.curiats.iramskr.IramskrMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PanicGuard {
    private static final ResourceLocation PANICKING = ResourceLocation.parse("spore_nightmare:panicking");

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

        if (instance != null && instance.getAmplifier() >= 1) {
            event.setCanceled(true);
        }
    }

    private PanicGuard() {
    }
}
