package com.curiats.iramskr.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Method;

@Pseudo
@Mixin(targets = "com.Harbinger.Spore.Sentities.Calamities.Hohlfresser", remap = false)
public abstract class SporeHohlfresserPartsGuardMixin {
    private static volatile Method getPartsMethod;
    private static volatile Method getChildMethod;
    private static volatile Method getSegmentsMethod;
    private static volatile Method createSegmentsMethod;

    @Inject(method = "m_8119_", at = @At("HEAD"), require = 0)
    private void iramskr$rebuildMissingParts(CallbackInfo ci) {
        Object self = this;
        if (!(self instanceof LivingEntity living) || living.level().isClientSide) {
            return;
        }
        try {
            if (getPartsMethod == null) {
                resolveMethods(self.getClass());
            }
            Object[] parts = (Object[]) getPartsMethod.invoke(self);
            boolean needsRebuild = parts == null;
            if (!needsRebuild) {
                int segments = (Integer) getSegmentsMethod.invoke(self);
                if (parts.length != segments) {
                    needsRebuild = true;
                } else {
                    for (Object part : parts) {
                        if (!(part instanceof LivingEntity partLiving) || !partLiving.isAlive()) {
                            needsRebuild = true;
                            break;
                        }
                    }
                }
            }
            if (!needsRebuild) {
                return;
            }
            Object child = getChildMethod.invoke(self);
            if (child != null && child.getClass().getName()
                    .equals("com.Harbinger.Spore.Sentities.BaseEntities.HohlMultipart")) {
                return;
            }
            createSegmentsMethod.invoke(self);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            // Compatibility guard: never make a different Spore failure from this hook.
        }
    }

    private static synchronized void resolveMethods(Class<?> type) throws NoSuchMethodException {
        if (getPartsMethod != null) {
            return;
        }
        Method parts = type.getMethod("getHolfParts");
        Method child = type.getMethod("getChild");
        Method segments = type.getDeclaredMethod("getSegments");
        Method create = type.getDeclaredMethod("createSegments");
        segments.setAccessible(true);
        create.setAccessible(true);
        getPartsMethod = parts;
        getChildMethod = child;
        getSegmentsMethod = segments;
        createSegmentsMethod = create;
    }
}
