package com.curiats.returncapsule.compat;

import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.event.InhibitorRemains;
import com.curiats.returncapsule.registry.ModItems;
import com.curiats.returncapsule.util.PolycrystallineMatrixCore;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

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
            Method register = api.getMethod("registerCurio", Item.class, curioInterface);
            Item[] items = {ModItems.INHIBITOR_REMAINS.get(), ModItems.POLYCRYSTALLINE_MATRIX_CORE.get()};
            for (int index = 0; index < items.length; index++) {
                Item item = items[index];
                Object proxy = Proxy.newProxyInstance(curioInterface.getClassLoader(), new Class<?>[]{curioInterface},
                        new Handler(item.getDescriptionId(), index == 1));
                register.invoke(null, item, proxy);
            }
            initialized = true;
            ReturnCapsuleMod.LOGGER.info("[curios] integration registered");
        } catch (Throwable throwable) {
            ReturnCapsuleMod.LOGGER.warn("[inhibitor] Curios integration unavailable: {}", throwable.toString());
        }
    }

    private static final class Handler implements InvocationHandler {
        private final String label;
        private final boolean core;

        private Handler(String label, boolean core) {
            this.label = label;
            this.core = core;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            String name = method.getName();
            if ("toString".equals(name)) {
                return label;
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

        private void note(Object[] args) {
            if (args == null) {
                return;
            }
            for (Object arg : args) {
                if (arg instanceof net.minecraft.world.entity.player.Player player) {
                    note(player);
                    return;
                }
            }
            if (args.length > 0 && args[0] != null) {
                try {
                    Method entity = args[0].getClass().getMethod("entity");
                    Object value = entity.invoke(args[0]);
                    if (value instanceof net.minecraft.world.entity.player.Player player) {
                        note(player);
                    }
                } catch (ReflectiveOperationException ignored) {
                }
            }
        }

        private void note(net.minecraft.world.entity.player.Player player) {
            if (core) {
                PolycrystallineMatrixCore.noteCurio(player);
            } else {
                InhibitorRemains.noteCurio(player);
            }
        }
    }

    public static ItemStack findEquipped(net.minecraft.world.entity.player.Player player, Item item) {
        if (player == null || !ModList.get().isLoaded("curios")) {
            return ItemStack.EMPTY;
        }
        try {
            Class<?> api = Class.forName("top.theillusivec4.curios.api.CuriosApi");
            Class<?> living = Class.forName("net.minecraft.world.entity.LivingEntity");
            Object optional = api.getMethod("getCuriosInventory", living).invoke(null, player);
            if (optional == null) {
                return ItemStack.EMPTY;
            }
            Object handler = optional.getClass().getMethod("orElse", Object.class).invoke(optional, (Object) null);
            if (handler == null) {
                return ItemStack.EMPTY;
            }
            Class<?> inventory = Class.forName("top.theillusivec4.curios.api.type.capability.ICuriosItemHandler");
            java.util.Map<?, ?> curios = (java.util.Map<?, ?>) inventory.getMethod("getCurios").invoke(handler);
            Class<?> stacksHandler = Class.forName("top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler");
            Class<?> dynamic = Class.forName("top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler");
            java.lang.reflect.Method getStacks = stacksHandler.getMethod("getStacks");
            java.lang.reflect.Method getSlots = dynamic.getMethod("getSlots");
            java.lang.reflect.Method getStack = dynamic.getMethod("getStackInSlot", int.class);
            for (Object stacksHandlerValue : curios.values()) {
                Object stacks = getStacks.invoke(stacksHandlerValue);
                int slots = (Integer) getSlots.invoke(stacks);
                for (int i = 0; i < slots; i++) {
                    ItemStack stack = (ItemStack) getStack.invoke(stacks, i);
                    if (stack != null && stack.is(item)) {
                        return stack;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return ItemStack.EMPTY;
    }

    private CuriosBridge() {
    }
}
