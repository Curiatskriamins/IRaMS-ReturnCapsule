package com.curiats.returncapsule.compat.ragdoll;

import com.curiats.returncapsule.ReturnCapsuleMod;

import javax.annotation.Nullable;
import java.lang.reflect.Method;

public final class RagdollSkinSupport {
    public static final String HUMANOID_TYPE = "returncapsule:base_humanoid";

    private static final String GET_MOB_TYPE = "getMobType";

    public static boolean isHumanoidRagdoll(@Nullable Object ragdoll) {
        if (ragdoll == null) {
            return false;
        }
        try {
            Method getter = ragdoll.getClass().getMethod(GET_MOB_TYPE);
            getter.setAccessible(true);
            return HUMANOID_TYPE.equals(getter.invoke(ragdoll));
        } catch (ReflectiveOperationException | RuntimeException exception) {
            ReturnCapsuleMod.LOGGER.debug("Could not read the ragdoll mob type: {}", exception.toString());
            return false;
        }
    }

    private RagdollSkinSupport() {
    }
}
