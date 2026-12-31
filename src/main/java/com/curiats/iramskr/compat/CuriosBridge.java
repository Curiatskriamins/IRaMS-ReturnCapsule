package com.curiats.iramskr.compat;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.UUID;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.event.BrokenCrystalEvents;
import com.curiats.iramskr.event.CounterattackDeterminationEvents;
import com.curiats.iramskr.event.InhibitorRemains;
import com.curiats.iramskr.registry.ModItems;
import com.curiats.iramskr.util.FusionKernelCore;
import com.curiats.iramskr.util.PolycrystallineMatrixCore;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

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
            Item[] items = {ModItems.INHIBITOR_REMAINS.get(), ModItems.POLYCRYSTALLINE_MATRIX_CORE.get(),
                    ModItems.FUSION_KERNEL.get(), ModItems.STIGMATA_VISCERANATHE.get(),
                    ModItems.BROKEN_CRYSTAL.get(), ModItems.COUNTERATTACK_DETERMINATION.get()};
            for (Item item : items) {
                Object proxy = Proxy.newProxyInstance(curioInterface.getClassLoader(), new Class<?>[]{curioInterface},
                        new Handler(item));
                register.invoke(null, item, proxy);
            }
            initialized = true;
            } catch (Throwable throwable) {
            IramskrMod.LOGGER.warn("[inhibitor] Curios integration unavailable: {}", throwable.toString());
        }
    }

    private static final class Handler implements InvocationHandler {
        private final Item item;

        private Handler(Item item) {
            this.item = item;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            String name = method.getName();
            if ("toString".equals(name)) {
                return item.getDescriptionId();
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
            if ("canUnequip".equals(name) && item == ModItems.BROKEN_CRYSTAL.get()) {
                Player player = playerFrom(args);
                return player == null || player.getRandom().nextFloat() < 0.5F;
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
            Player player = playerFrom(args);
            if (player != null) {
                note(player);
            }
        }

        private static Player playerFrom(Object[] args) {
            if (args == null) {
                return null;
            }
            for (Object arg : args) {
                if (arg instanceof Player player) {
                    return player;
                }
            }
            if (args.length > 0 && args[0] != null) {
                try {
                    Method entity = args[0].getClass().getMethod("entity");
                    Object value = entity.invoke(args[0]);
                    if (value instanceof Player player) {
                        return player;
                    }
                } catch (ReflectiveOperationException ignored) {
                }
            }
            return null;
        }

        private void note(Player player) {
            if (item == ModItems.BROKEN_CRYSTAL.get()) {
                BrokenCrystalEvents.noteCurio(player);
            } else if (item == ModItems.POLYCRYSTALLINE_MATRIX_CORE.get()) {
                PolycrystallineMatrixCore.noteCurio(player);
            } else if (item == ModItems.FUSION_KERNEL.get()) {
                FusionKernelCore.noteCurio(player);
            } else if (item == ModItems.STIGMATA_VISCERANATHE.get()) {
                return;
            } else if (item == ModItems.COUNTERATTACK_DETERMINATION.get()) {
                CounterattackDeterminationEvents.noteCurio(player);
            } else {
                InhibitorRemains.noteCurio(player);
            }
        }
    }

    public static ItemStack findEquipped(Player player, Item item) {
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
            Map<?, ?> curios = (Map<?, ?>) inventory.getMethod("getCurios").invoke(handler);
            Class<?> stacksHandler = Class.forName("top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler");
            Class<?> dynamic = Class.forName("top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler");
            Method getStacks = stacksHandler.getMethod("getStacks");
            Method getSlots = dynamic.getMethod("getSlots");
            Method getStack = dynamic.getMethod("getStackInSlot", int.class);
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

    public static double curioAttackFactor(Player player, double baseAttack) {
        if (player == null || baseAttack <= 0.0D || !ModList.get().isLoaded("curios")) {
            return 1.0D;
        }
        try {
            Class<?> api = Class.forName("top.theillusivec4.curios.api.CuriosApi");
            Class<?> living = Class.forName("net.minecraft.world.entity.LivingEntity");
            Object optional = api.getMethod("getCuriosInventory", living).invoke(null, player);
            if (optional == null) {
                return 1.0D;
            }
            Object handler = optional.getClass().getMethod("orElse", Object.class).invoke(optional, (Object) null);
            if (handler == null) {
                return 1.0D;
            }
            Class<?> inventory = Class.forName("top.theillusivec4.curios.api.type.capability.ICuriosItemHandler");
            Map<?, ?> curios = (Map<?, ?>) inventory.getMethod("getCurios").invoke(handler);
            Class<?> stacksHandler = Class.forName("top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler");
            Class<?> dynamic = Class.forName("top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler");
            Method getStacks = stacksHandler.getMethod("getStacks");
            Method getSlots = dynamic.getMethod("getSlots");
            Method getStack = dynamic.getMethod("getStackInSlot", int.class);
            Class<?> slotContextClass = Class.forName("top.theillusivec4.curios.api.SlotContext");
            java.lang.reflect.Constructor<?> slotContext = slotContextClass.getConstructor(
                    String.class, living, int.class, boolean.class, boolean.class);
            Method getAttributeModifiers = api.getMethod("getAttributeModifiers",
                    slotContextClass, UUID.class, ItemStack.class);
            double addition = 0.0D;
            double multiplyBase = 0.0D;
            double multiplyTotal = 1.0D;
            for (Map.Entry<?, ?> entry : curios.entrySet()) {
                String identifier = String.valueOf(entry.getKey());
                Object stacks = getStacks.invoke(entry.getValue());
                int slots = (Integer) getSlots.invoke(stacks);
                for (int index = 0; index < slots; index++) {
                    ItemStack stack = (ItemStack) getStack.invoke(stacks, index);
                    if (stack == null || stack.isEmpty()) {
                        continue;
                    }
                    try {
                        Object context = slotContext.newInstance(identifier, player, index, false, true);
                        Object result = getAttributeModifiers.invoke(null, context, player.getUUID(), stack);
                        if (!(result instanceof com.google.common.collect.Multimap<?, ?> raw)) {
                            continue;
                        }
                        for (Object value : ((com.google.common.collect.Multimap) raw)
                                .get(Attributes.ATTACK_DAMAGE)) {
                            if (!(value instanceof AttributeModifier modifier)) {
                                continue;
                            }
                            if (modifier.getOperation() == AttributeModifier.Operation.ADDITION) {
                                addition += modifier.getAmount();
                            } else if (modifier.getOperation() == AttributeModifier.Operation.MULTIPLY_BASE) {
                                multiplyBase += modifier.getAmount();
                            } else if (modifier.getOperation() == AttributeModifier.Operation.MULTIPLY_TOTAL) {
                                multiplyTotal *= 1.0D + modifier.getAmount();
                            }
                        }
                    } catch (ReflectiveOperationException | RuntimeException ignored) {
                    }
                }
            }
            double factor = (baseAttack + addition + baseAttack * multiplyBase) * multiplyTotal / baseAttack;
            return Double.isFinite(factor) && factor > 0.0D ? factor : 1.0D;
        } catch (Throwable ignored) {
            return 1.0D;
        }
    }

    private CuriosBridge() {
    }
}
