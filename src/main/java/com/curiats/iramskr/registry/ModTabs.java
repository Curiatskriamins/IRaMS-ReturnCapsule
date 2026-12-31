package com.curiats.iramskr.registry;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.item.StandardIssueSwordItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, IramskrMod.MODID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.iramskr"))
                    .icon(() -> new ItemStack(ModItems.CAPSULE.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.CAPSULE_CALLER.get());
                        output.accept(ModItems.TRANSPORT_DESIGNATOR.get());
                        output.accept(ModItems.KILL_MARKER_INDICATOR.get());
                        output.accept(ModItems.CAPSULE.get());
                        output.accept(ModItems.MANNED_CAPSULE.get());
                        output.accept(ModItems.INTEGRATED_SPACE_CENTER_CONSOLE.get());
                        output.accept(ModItems.GLOBAL_STEEL_BEATING_CENTER.get());
                        output.accept(ModItems.STANDARD_STORAGE_ANCHOR.get());
                        output.accept(ModItems.INHIBITOR_REMAINS.get());
                        output.accept(ModItems.POLYCRYSTALLINE_MATRIX_CORE.get());
                        output.accept(ModItems.FUSION_KERNEL.get());
                        output.accept(ModItems.STIGMATA_VISCERANATHE.get());
                        output.accept(ModItems.BROKEN_CRYSTAL.get());
                        output.accept(ModItems.COUNTERATTACK_DETERMINATION.get());
                        output.accept(ModItems.BASE_HUMANOID_SPAWN_EGG.get());
                        output.accept(ModItems.STANDARD_ISSUE_HELMET.get());
                        output.accept(ModItems.STANDARD_ISSUE_CHESTPLATE.get());
                        output.accept(ModItems.STANDARD_ISSUE_LEGGINGS.get());
                        output.accept(ModItems.STANDARD_ISSUE_BOOTS.get());
                        output.accept(StandardIssueSwordItem.createStack());
                        output.accept(ModItems.STANDARD_ISSUE_CORE.get());
                        output.accept(ModItems.ADVANCED_DAGGER.get());
                        output.accept(ModItems.NEW_ORDER.get());
                        output.accept(ModItems.STORAGE_CRYSTAL.get());
        output.accept(ModItems.CDCHO.get());
                        output.accept(ModItems.GENERAL_STEEL.get());
                    })
                    .build());

    private ModTabs() {
    }
}
