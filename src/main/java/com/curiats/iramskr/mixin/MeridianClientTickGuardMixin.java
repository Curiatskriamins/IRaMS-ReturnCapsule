package com.curiats.iramskr.mixin;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import com.curiats.iramskr.IramskrMod;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.leclowndu93150.meridian.obf.sh", remap = false)
public abstract class MeridianClientTickGuardMixin {
    private static volatile Method stateMethod;
    private static volatile Method tickMethod;
    private static volatile boolean disabled;

    @Inject(method = "onClientTick", at = @At("HEAD"), cancellable = true, require = 0)
    private void iramskr$guardMeridianTick(TickEvent.ClientTickEvent event, CallbackInfo info) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        info.cancel();
        if (disabled) {
            return;
        }
        try {
            Method stateMethodValue = stateMethod;
            if (stateMethodValue == null) {
                Class<?> factory = Class.forName("com.leclowndu93150.meridian.obf.ug");
                for (Method candidate : factory.getMethods()) {
                    if ("a".equals(candidate.getName()) && candidate.getParameterCount() == 0
                            && candidate.getReturnType() != void.class) {
                        stateMethodValue = candidate;
                        break;
                    }
                }
                if (stateMethodValue == null) {
                    return;
                }
                stateMethod = stateMethodValue;
            }
            Object state = stateMethodValue.invoke(null);
            if (state == null) {
                return;
            }
            Method tickMethodValue = tickMethod;
            if (tickMethodValue == null) {
                for (Method candidate : state.getClass().getMethods()) {
                    if ("a".equals(candidate.getName()) && candidate.getParameterCount() == 0
                            && candidate.getReturnType() == void.class) {
                        tickMethodValue = candidate;
                        tickMethod = candidate;
                        break;
                    }
                }
                if (tickMethodValue == null) {
                    return;
                }
            }
            tickMethodValue.invoke(state);
        } catch (InvocationTargetException exception) {
            if (exception.getCause() instanceof IndexOutOfBoundsException) {
                disabled = true;
                IramskrMod.LOGGER.warn("[compat] Meridian client tick stopped after its LOD sampler "
                        + "threw an IndexOutOfBoundsException");
                return;
            }
            throw new RuntimeException(exception.getCause());
        } catch (ReflectiveOperationException exception) {
            IramskrMod.LOGGER.warn("[compat] Meridian client tick guard failed: {}",
                    exception.toString());
        }
    }
}
