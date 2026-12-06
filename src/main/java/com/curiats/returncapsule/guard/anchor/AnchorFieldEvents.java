package com.curiats.returncapsule.guard.anchor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.guard.effects.PlayerEquipmentEffects;
import com.curiats.returncapsule.util.AnchorField;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingConversionEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AnchorFieldEvents {
    private static final Map<UUID, ResourceKey<Level>> FLAGGED_PETS = new ConcurrentHashMap<>();

    private static int tick;

    private AnchorFieldEvents() {
    }

    @SubscribeEvent
    public static void onConversion(LivingConversionEvent.Pre event) {
        if (event.getEntity().level() instanceof ServerLevel level
                && AnchorField.covers(level, event.getEntity().position())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)
                || !AnchorField.covers(level, event.getEntity().position())) {
            return;
        }
        MobEffectInstance instance = event.getEffectInstance();
        if (instance == null) {
            return;
        }
        if (!(event.getEntity() instanceof TamableAnimal pet) || pet.getOwnerUUID() == null) {
            return;
        }
        if (PlayerEquipmentEffects.isBlocked(instance)) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent event) {
        float multiplier = AnchorField.damageMultiplier(event.getSource().getDirectEntity(), event.getSource());
        if (multiplier > 1.0F) {
            event.setAmount(event.getAmount() * multiplier);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ++tick % 2 != 0) {
            return;
        }
        MinecraftServer server = event.getServer();
        if (server == null) {
            return;
        }

        AnchorField.restoreLeftovers(server);
        for (ServerLevel level : server.getAllLevels()) {
            List<ServerPlayer> anchors = new ArrayList<>();
            for (ServerPlayer player : level.players()) {
                if (!player.isSpectator() && AnchorField.held(player)) {
                    anchors.add(player);
                }
            }
            if (anchors.isEmpty()) {
                continue;
            }

            Set<Projectile> projectiles = new HashSet<>();
            for (ServerPlayer player : anchors) {
                projectiles.addAll(level.getEntitiesOfClass(Projectile.class, AnchorField.area(player)));
            }
            for (Projectile projectile : projectiles) {
                AnchorField.slow(projectile, anchors);
            }
        }

        if (tick % 20 == 0) {
            refreshPetImmunity(server);
        }
    }

    private static void refreshPetImmunity(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            for (ServerPlayer player : level.players()) {
                if (player.isSpectator() || !AnchorField.held(player)) {
                    continue;
                }
                for (TamableAnimal pet : level.getEntitiesOfClass(TamableAnimal.class, AnchorField.area(player))) {
                    if (pet.getOwnerUUID() == null) {
                        continue;
                    }
                    FLAGGED_PETS.put(pet.getUUID(), level.dimension());
                }
            }
        }
        Iterator<Map.Entry<UUID, ResourceKey<Level>>> iterator = FLAGGED_PETS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, ResourceKey<Level>> entry = iterator.next();
            ServerLevel level = server.getLevel(entry.getValue());
            if (level == null) {
                iterator.remove();
                continue;
            }
            Entity entity = level.getEntity(entry.getKey());
            if (!(entity instanceof TamableAnimal pet) || pet.isRemoved()) {
                iterator.remove();
                continue;
            }
            if (!AnchorField.covers(level, pet.position())) {
                iterator.remove();
            }
        }
    }
}
