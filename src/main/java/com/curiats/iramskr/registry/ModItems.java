package com.curiats.iramskr.registry;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.item.AdvancedDaggerItem;
import com.curiats.iramskr.item.BrokenCrystalItem;
import com.curiats.iramskr.item.CapsuleCallerItem;
import com.curiats.iramskr.item.CounterattackDeterminationItem;
import com.curiats.iramskr.item.FusionKernelCoreItem;
import com.curiats.iramskr.item.GeneralSteelItem;
import com.curiats.iramskr.item.HumanoidArmorItem;
import com.curiats.iramskr.item.InhibitorRemainsItem;
import com.curiats.iramskr.item.KillMarkerItem;
import com.curiats.iramskr.item.NewOrderItem;
import com.curiats.iramskr.item.PolycrystallineMatrixCoreItem;
import com.curiats.iramskr.item.StandardIssueSwordItem;
import com.curiats.iramskr.item.StandardStorageAnchorItem;
import com.curiats.iramskr.item.StorageCrystalItem;
import com.curiats.iramskr.item.StigmataVisceranatheItem;
import com.curiats.iramskr.item.SupplyCapsuleBlockItem;
import com.curiats.iramskr.item.TransportDesignatorItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, IramskrMod.MODID);

    public static final RegistryObject<Item> CAPSULE_CALLER = ITEMS.register("capsule_caller",
            () -> new CapsuleCallerItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<BlockItem> CAPSULE = ITEMS.register("capsule",
            () -> new SupplyCapsuleBlockItem(new Item.Properties().stacksTo(1).fireResistant()));

    public static final RegistryObject<BlockItem> MANNED_CAPSULE = ITEMS.register("manned_capsule",
            () -> new SupplyCapsuleBlockItem(ModBlocks.MANNED_CAPSULE,
                    new Item.Properties().stacksTo(1).fireResistant()));

    public static final RegistryObject<Item> TRANSPORT_DESIGNATOR = ITEMS.register("transport_designator",
            () -> new TransportDesignatorItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> STANDARD_STORAGE_ANCHOR = ITEMS.register("standard_storage_anchor",
            () -> new StandardStorageAnchorItem(
                    new Item.Properties().stacksTo(1)));

    public static final RegistryObject<BlockItem> INTEGRATED_SPACE_CENTER_CONSOLE = ITEMS.register("integrated_space_center_console",
            () -> new BlockItem(ModBlocks.INTEGRATED_SPACE_CENTER_CONSOLE.get(), new Item.Properties()));

    public static final RegistryObject<BlockItem> GLOBAL_STEEL_BEATING_CENTER = ITEMS.register("global_steel_beating_center",
            () -> new BlockItem(ModBlocks.GLOBAL_STEEL_BEATING_CENTER.get(), new Item.Properties()));

    public static final RegistryObject<Item> KILL_MARKER_INDICATOR = ITEMS.register("kill_marker_indicator",
            () -> new KillMarkerItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> BASE_HUMANOID_SPAWN_EGG = ITEMS.register("base_humanoid_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.BASE_HUMANOID, 0xE4E4E4, 0x2A2A2A,
                    new Item.Properties()));

    public static final RegistryObject<Item> STANDARD_ISSUE_HELMET = ITEMS.register("standard_issue_helmet",
            () -> new HumanoidArmorItem(ArmorItem.Type.HELMET, new Item.Properties()));

    public static final RegistryObject<Item> STANDARD_ISSUE_CHESTPLATE = ITEMS.register("standard_issue_chestplate",
            () -> new HumanoidArmorItem(ArmorItem.Type.CHESTPLATE, new Item.Properties()));

    public static final RegistryObject<Item> STANDARD_ISSUE_LEGGINGS = ITEMS.register("standard_issue_leggings",
            () -> new HumanoidArmorItem(ArmorItem.Type.LEGGINGS, new Item.Properties()));

    public static final RegistryObject<Item> STANDARD_ISSUE_BOOTS = ITEMS.register("standard_issue_boots",
            () -> new HumanoidArmorItem(ArmorItem.Type.BOOTS, new Item.Properties()));

    public static final RegistryObject<Item> STANDARD_ISSUE_SWORD = ITEMS.register("standard_issue_sword",
            () -> new StandardIssueSwordItem(new Item.Properties()));

    public static final RegistryObject<Item> STANDARD_ISSUE_CORE = ITEMS.register("standard_issue_core",
            () -> new Item(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> ADVANCEMENT_FLARE = ITEMS.register("advancement_flare",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> INHIBITOR_REMAINS = ITEMS.register("inhibitor_remains",
            () -> new InhibitorRemainsItem(new Item.Properties()));

    public static final RegistryObject<Item> POLYCRYSTALLINE_MATRIX_CORE = ITEMS.register("polycrystalline_matrix_core",
            () -> new PolycrystallineMatrixCoreItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> FUSION_KERNEL = ITEMS.register("fusion_kernel",
            () -> new FusionKernelCoreItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> STIGMATA_VISCERANATHE = ITEMS.register("stigmata_visceranathe",
            () -> new StigmataVisceranatheItem(new Item.Properties()));

    public static final RegistryObject<Item> BROKEN_CRYSTAL = ITEMS.register("broken_crystal",
            () -> new BrokenCrystalItem(new Item.Properties()));

    public static final RegistryObject<Item> COUNTERATTACK_DETERMINATION = ITEMS.register("counterattack_determination",
            () -> new CounterattackDeterminationItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> NEW_ORDER = ITEMS.register("new_order",
            () -> new NewOrderItem(new Item.Properties().stacksTo(1).fireResistant()));

    public static final RegistryObject<Item> STORAGE_CRYSTAL = ITEMS.register("storage_crystal",
            () -> new StorageCrystalItem(
                    new Item.Properties().stacksTo(1).durability(100)));

    public static final RegistryObject<Item> ADVANCED_DAGGER = ITEMS.register("advanced_dagger",
            () -> new AdvancedDaggerItem(
                    new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> CDCHO = ITEMS.register("cdcho",
            () -> new com.curiats.iramskr.item.CDCHO(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> GENERAL_STEEL = ITEMS.register("general_steel",
            () -> new GeneralSteelItem(new Item.Properties()));

    private ModItems() {
    }
}
