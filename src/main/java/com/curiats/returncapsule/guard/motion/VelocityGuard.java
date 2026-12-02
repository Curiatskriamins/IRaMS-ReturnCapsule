package com.curiats.returncapsule.guard.motion;
import com.curiats.returncapsule.guard.context.ServerHurtContext;
import com.curiats.returncapsule.guard.context.ServerPacketContext;
import com.curiats.returncapsule.guard.context.ServerPlayerTickContext;
import com.curiats.returncapsule.guard.context.TickingContext;
import com.curiats.returncapsule.guard.motion.VelocityGuard;
import com.curiats.returncapsule.guard.position.ForcedDisplacementGuard;


import com.curiats.returncapsule.Config;
import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.compat.PlayerEquipment;
import com.curiats.returncapsule.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID,
        bus = net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus.FORGE)
public final class VelocityGuard {
    private static final java.util.Map<UUID, Long> LAST_BLOCK = new ConcurrentHashMap<>();

    private static final java.util.Map<UUID, Integer> BLOCKED = new ConcurrentHashMap<>();

    public static boolean hasAnchor(Player player) {
        if (!Config.ANCHOR_GUARD_ENABLED.get()) {
            return false;
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(ModItems.STANDARD_STORAGE_ANCHOR.get())
                    && com.curiats.returncapsule.item.StandardStorageAnchorItem.guardEnabled(stack)) {
                return true;
            }
        }
        ItemStack offhand = player.getOffhandItem();
        return offhand.is(ModItems.STANDARD_STORAGE_ANCHOR.get())
                && com.curiats.returncapsule.item.StandardStorageAnchorItem.guardEnabled(offhand);
    }

    public static boolean shouldBlockClient(Player player) {
        if (player.isFallFlying()) {
            return false;
        }
        if (!hasAnchor(player)) {
            return false;
        }
        count(player);
        return true;
    }

    public static boolean shouldBlockServer(ServerPlayer player) {
        if (player.isFallFlying() || player.isChangingDimension()) {
            return false;
        }
        if (!ForcedDisplacementGuard.hasGuard(player)) {
            return false;
        }

        if (com.curiats.returncapsule.guard.context.ServerPlayerTickContext.inside()
                || com.curiats.returncapsule.guard.context.ServerHurtContext.inside()
                || com.curiats.returncapsule.guard.context.ServerPacketContext.inside()) {
            return false;
        }
        var actor = com.curiats.returncapsule.guard.context.TickingContext.current();
        if (actor == player || actorOwnedBy(actor, player)
                || (player.getVehicle() != null && actor == player.getVehicle())) {
            return false;
        }

        count(player);
        return true;
    }

    private static boolean actorOwnedBy(net.minecraft.world.entity.Entity actor, Player player) {
        if (actor instanceof net.minecraft.world.entity.projectile.Projectile projectile) {
            return projectile.getOwner() == player;
        }
        if (actor instanceof net.minecraft.world.entity.OwnableEntity ownable) {
            return player.getUUID().equals(ownable.getOwnerUUID());
        }
        return false;
    }

    private static void count(Player player) {
        long now = player.level().getGameTime();
        int total = BLOCKED.merge(player.getUUID(), 1, Integer::sum);
        Long last = LAST_BLOCK.put(player.getUUID(), now);
        if (last == null || now - last > 200L) {
            ReturnCapsuleMod.LOGGER.info("[velocity-guard] blocking external motion player={} total={}",
                    player.getName().getString(), total);
        }
    }

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void resetContext(net.minecraftforge.event.TickEvent.ServerTickEvent event) {
        if (event.phase == net.minecraftforge.event.TickEvent.Phase.START) {
            com.curiats.returncapsule.guard.context.ServerPlayerTickContext.reset();
        }
    }

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        forget(event.getEntity().getUUID());
    }

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void onDeath(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player) {
            forget(player.getUUID());
        }
    }

    public static void forget(UUID id) {
        LAST_BLOCK.remove(id);
        BLOCKED.remove(id);
    }

    private VelocityGuard() {
    }
}
