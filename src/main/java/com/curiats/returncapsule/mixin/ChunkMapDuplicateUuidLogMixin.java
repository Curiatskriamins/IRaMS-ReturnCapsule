package com.curiats.returncapsule.mixin;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.curiats.returncapsule.ReturnCapsuleMod;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkMap.class)
public abstract class ChunkMapDuplicateUuidLogMixin {
    private static final Set<UUID> LOGGED = ConcurrentHashMap.newKeySet();

    @Inject(method = "addEntity", at = @At("HEAD"))
    private void returncapsule$logDuplicateUuid(Entity entity, CallbackInfo info) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        Entity existing = level.getEntity(entity.getUUID());
        if (existing == null || existing == entity || !LOGGED.add(entity.getUUID())) {
            return;
        }
        ReturnCapsuleMod.LOGGER.warn("[duplicate-uuid] adding {} {} at {}; already loaded {} {}",
                entity.getType(), entity.getUUID(), entity.blockPosition(),
                existing.getType(), existing.getUUID(), new Throwable("duplicate entity add"));
    }
}
