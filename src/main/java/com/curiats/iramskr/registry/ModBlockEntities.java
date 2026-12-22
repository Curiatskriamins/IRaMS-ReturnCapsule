package com.curiats.iramskr.registry;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.block.SupplyCapsuleBlockEntity;
import com.curiats.iramskr.block.MannedCapsuleBlockEntity;
import com.curiats.iramskr.block.TransportMarkerBlockEntity;
import com.curiats.iramskr.block.GlowBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, IramskrMod.MODID);

    public static final RegistryObject<BlockEntityType<SupplyCapsuleBlockEntity>> CAPSULE =
            BLOCK_ENTITIES.register("capsule", () -> BlockEntityType.Builder
                    .of(SupplyCapsuleBlockEntity::new, ModBlocks.CAPSULE.get())
                    .build(null));

    public static final RegistryObject<BlockEntityType<MannedCapsuleBlockEntity>> MANNED_CAPSULE =
            BLOCK_ENTITIES.register("manned_capsule", () -> BlockEntityType.Builder
                    .of(MannedCapsuleBlockEntity::new, ModBlocks.MANNED_CAPSULE.get())
                    .build(null));

    public static final RegistryObject<BlockEntityType<TransportMarkerBlockEntity>> TRANSPORT_MARKER =
            BLOCK_ENTITIES.register("transport_marker", () -> BlockEntityType.Builder
                    .of(TransportMarkerBlockEntity::new, ModBlocks.TRANSPORT_MARKER.get())
                    .build(null));

    public static final RegistryObject<BlockEntityType<GlowBlockEntity>> GLOW =
            BLOCK_ENTITIES.register("glow", () -> BlockEntityType.Builder
                    .of(GlowBlockEntity::new,
                            ModBlocks.GLOBAL_STEEL_BEATING_CENTER.get(),
                            ModBlocks.INTEGRATED_SPACE_CENTER_CONSOLE.get())
                    .build(null));

    private ModBlockEntities() {
    }
}
