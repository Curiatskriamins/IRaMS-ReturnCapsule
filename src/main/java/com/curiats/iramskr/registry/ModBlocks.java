package com.curiats.iramskr.registry;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.block.SupplyCapsuleBlock;
import com.curiats.iramskr.block.CapsulePartBlock;
import com.curiats.iramskr.block.GlobalSteelBeatingCenterBlock;
import com.curiats.iramskr.block.IntegratedSpaceCenterConsoleBlock;
import com.curiats.iramskr.block.MannedCapsuleBlock;
import com.curiats.iramskr.block.TransportMarkerBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, IramskrMod.MODID);

    public static final RegistryObject<SupplyCapsuleBlock> CAPSULE = BLOCKS.register("capsule",
            () -> new SupplyCapsuleBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(20.0F, 1200.0F).requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .pushReaction(PushReaction.BLOCK)
                    .noOcclusion()
                    .dynamicShape()
                    .isRedstoneConductor((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false)));

    public static final RegistryObject<SupplyCapsuleBlock> MANNED_CAPSULE = BLOCKS.register("manned_capsule",
            () -> new MannedCapsuleBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(20.0F, 1200.0F).requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .pushReaction(PushReaction.BLOCK)
                    .noOcclusion()
                    .dynamicShape()
                    .isRedstoneConductor((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false)));

    public static final RegistryObject<CapsulePartBlock> CAPSULE_PART = BLOCKS.register("capsule_part",
            () -> new CapsulePartBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(20.0F, 1200.0F).requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .noLootTable()
                    .isRedstoneConductor((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false)
                    .pushReaction(PushReaction.BLOCK)));

    public static final RegistryObject<TransportMarkerBlock> TRANSPORT_MARKER = BLOCKS.register("transport_marker",
            () -> new TransportMarkerBlock(BlockBehaviour.Properties.of()
                    .noCollission()
                    .noOcclusion()
                    .noLootTable()
                    .strength(-1.0F, 3600000.0F)
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false)
                    .pushReaction(PushReaction.BLOCK)));

    public static final RegistryObject<IntegratedSpaceCenterConsoleBlock> INTEGRATED_SPACE_CENTER_CONSOLE =
            BLOCKS.register("integrated_space_center_console", () -> new IntegratedSpaceCenterConsoleBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(5.0F, 6.0F)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.METAL)
                            .noOcclusion()));

    public static final RegistryObject<GlobalSteelBeatingCenterBlock> GLOBAL_STEEL_BEATING_CENTER =
            BLOCKS.register("global_steel_beating_center", () -> new GlobalSteelBeatingCenterBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(5.0F, 6.0F)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.METAL)
                            .noOcclusion()));

    private ModBlocks() {
    }
}
