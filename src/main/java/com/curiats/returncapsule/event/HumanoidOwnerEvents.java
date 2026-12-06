package com.curiats.returncapsule.event;

import java.util.UUID;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.entity.humanoid.NeutralHumanoid;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HumanoidOwnerEvents {
    private static final double ATTRIBUTION_RADIUS = 12.0D;

    private HumanoidOwnerEvents() {
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof NeutralHumanoid humanoid)) {
            return;
        }
        if (humanoid.getOwnerUUID() != null || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Player nearest = level.getNearestPlayer(humanoid, ATTRIBUTION_RADIUS);
        if (nearest != null) {
            humanoid.setOwnerUUID(nearest.getUUID());
        }
    }

    public static int ownedCount(ServerLevel level, UUID owner) {
        int count = 0;
        for (NeutralHumanoid humanoid : level.getEntitiesOfClass(NeutralHumanoid.class,
                new AABB(-3.0E7D, -2048.0D, -3.0E7D, 3.0E7D, 4096.0D, 3.0E7D))) {
            if (humanoid.isAlive() && owner.equals(humanoid.getOwnerUUID())) {
                count++;
            }
        }
        return count;
    }
}
