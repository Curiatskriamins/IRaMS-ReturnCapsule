package com.curiats.iramskr.mixin;

import java.lang.reflect.Field;
import java.util.UUID;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityUuidFallbackMixin {
    private static final Field UUID_FIELD = findUuidField();

    @Inject(method = "getUUID", at = @At("HEAD"), cancellable = true, require = 0)
    private void iramskr$neverNullUuid(CallbackInfoReturnable<UUID> info) {
        if (UUID_FIELD == null) {
            return;
        }
        try {
            UUID value = (UUID) UUID_FIELD.get(this);
            if (value == null) {
                value = UUID.randomUUID();
                UUID_FIELD.set(this, value);
            }
            info.setReturnValue(value);
        } catch (ReflectiveOperationException ignored) {
        }
    }

    private static Field findUuidField() {
        for (Field field : Entity.class.getDeclaredFields()) {
            if (field.getType() == UUID.class) {
                field.setAccessible(true);
                return field;
            }
        }
        return null;
    }
}
