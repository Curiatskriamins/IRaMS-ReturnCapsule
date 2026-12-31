package com.curiats.iramskr.guard.damage;

import com.curiats.iramskr.Config;
import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.compat.PlayerEquipment;
import com.curiats.iramskr.event.CounterattackDeterminationEvents;
import com.curiats.iramskr.util.TrueDamage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Below 30% health the set reflects part of every incoming hit back to the attacker.
 * The share grows as health drops and is capped at 95%, so the player keeps taking 5%
 * of the hit (which still goes through conversion and mitigation).
 * This legacy set reflection only runs while Counterattack Determination is equipped;
 * all outgoing counterattack damage is routed through that item's helper.
 *
 * The reflected hit uses the IRaMS damage type, which is registered in every bypass tag
 * (armor, resistance, invulnerability, cooldown, shield, effects, enchantments) so no
 * mob can nullify it, and it is attributed to the player so "damage from a player"
 * whitelists accept it as well.
 */
@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class StandardReflection {
    private static final float HEALTH_THRESHOLD = 0.30F;

    private static final float MIN_SHARE = 0.50F;

    private static final float MAX_SHARE = 0.95F;

    private StandardReflection() {
    }

    /**
     * Below 30% health the player is fully immune to damage without an attacker entity
     * (fall, fire, void, magic, direct hurt from mods); such damage has nothing to reflect.
     */
    private static LivingEntity resolveAttacker(DamageSource source, ServerPlayer player) {
        Entity direct = source.getDirectEntity();
        Entity causing = source.getEntity();
        for (Entity candidate : new Entity[]{causing, direct}) {
            if (candidate instanceof LivingEntity living && living != player
                    && !living.level().isClientSide && !living.isDeadOrDying()) {
                return living;
            }
        }
        return null;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingHurtEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!Config.EQUIPMENT_SET_ENABLED.get() || !PlayerEquipment.wearingFullSet(player)) {
            return;
        }
        if (!CounterattackDeterminationEvents.isEquipped(player)) {
            return;
        }
        DamageSource source = event.getSource();
        if (CounterattackDeterminationEvents.wouldAbsorb(player, source)) {
            return;
        }
        if (source.is(TrueDamage.IRAMS)) {
            return;
        }
        LivingEntity attacker = resolveAttacker(source, player);
        float maxHealth = player.getMaxHealth();
        if (maxHealth <= 0.0F) {
            return;
        }
        float fraction = player.getHealth() / maxHealth;
        if (fraction >= HEALTH_THRESHOLD) {
            return;
        }
        float amount = event.getAmount();
        if (amount <= 0.0F) {
            return;
        }
        float clampFraction = Math.max(0.0F, fraction);
        float share = MIN_SHARE + (HEALTH_THRESHOLD - clampFraction) / HEALTH_THRESHOLD
                * (MAX_SHARE - MIN_SHARE);
        share = Math.min(MAX_SHARE, Math.max(MIN_SHARE, share));

        if (attacker == null) {
            event.setCanceled(true);
            return;
        }
        float reflected = amount * share;
        event.setAmount(amount * (1.0F - share));
        CounterattackDeterminationEvents.dealCounterattack(player, attacker, reflected);
    }
}
