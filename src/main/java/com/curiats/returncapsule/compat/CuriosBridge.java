package com.curiats.returncapsule.compat;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.event.InhibitorRemains;
import com.curiats.returncapsule.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * Optional Curios integration, kept reflection only so the mod never needs the Curios classes on its classpath.
 *
 * <p>The item is registered as a curio for every slot; the proxy reports "equippable" and forwards curio ticks to the
 * inhibitor so it knows an equipped copy is active.</p>
 */
public final class CuriosBridge {

    private static boolean initialized;

    public static void bootstrap(FMLCommonSetupEvent event) {
        event.enqueueWork(CuriosBridge::init);
    }

    private static void init() {
        if (initialized || !ModList.get().isLoaded("curios")) {
            return;
        }
        try {
            Class<?> api = Class.forName("top.theillusivec4.curios.api.CuriosApi");
            Class<?> curioInterface = Class.forName("top.theillusivec4.curios.api.type.capability.ICurioItem");
            Item item = ModItems.INHIBITOR_REMAINS.get();
            Object proxy = Proxy.newProxyInstance(curioInterface.getClassLoader(), new Class<?>[]{curioInterface},
                    new Handler());
            Method register = api.getMethod("registerCurio", Item.class, curioInterface);
            register.invoke(null, item, proxy);
            initialized = true;
            ReturnCapsuleMod.LOGGER.info("[inhibitor] Curios integration registered");
        } catch (Throwable throwable) {
            ReturnCapsuleMod.LOGGER.warn("[inhibitor] Curios integration unavailable: {}", throwable.toString());
        }
    }

    private static final class Handler implements InvocationHandler {

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            String name = method.getName();
            if ("toString".equals(name)) {
                return "returncapsule:inhibitor_curio";
            }
            if ("hashCode".equals(name)) {
                return System.identityHashCode(proxy);
            }
            if ("equals".equals(name)) {
                return proxy == (args == null || args.length == 0 ? null : args[0]);
            }
            if ("curioTick".equals(name)) {
                note(args);
                return null;
            }
            if ("hasCurioCapability".equals(name) || "canEquip".equals(name)
                    || "canUnequip".equals(name) || "canRightClickEquip".equals(name)
                    || "canSync".equals(name)) {
                return true;
            }
            if (method.isDefault()) {
                return InvocationHandler.invokeDefault(proxy, method, args);
            }
            Class<?> type = method.getReturnType();
            if (type == boolean.class) {
                return false;
            }
            if (type == int.class) {
                return 0;
            }
            if (type == long.class) {
                return 0L;
            }
            if (type == float.class) {
                return 0.0F;
            }
            if (type == double.class) {
                return 0.0D;
            }
            if (type == ItemStack.class) {
                return ItemStack.EMPTY;
            }
            return null;
        }

        private static void note(Object[] args) {
            if (args == null) {
                return;
            }
            for (Object arg : args) {
                if (arg instanceof net.minecraft.world.entity.player.Player player) {
                    InhibitorRemains.noteCurio(player);
                    return;
                }
            }
            if (args.length > 0 && args[0] != null) {
                try {
                    Method entity = args[0].getClass().getMethod("entity");
                    Object value = entity.invoke(args[0]);
                    if (value instanceof net.minecraft.world.entity.player.Player player) {
                        InhibitorRemains.noteCurio(player);
                    }
                } catch (ReflectiveOperationException ignored) {
                    // A changed Curios API only costs the curio tick shortcut, the inventory check still works.
                }
            }
        }
    }

    private CuriosBridge() {
    }
}
