package com.curiats.iramskr.util;

import javax.annotation.Nullable;

import com.curiats.iramskr.IramskrMod;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;

public final class TrueDamage {
    public static final ResourceKey<DamageType> CAPSULE_IMPACT =
            ResourceKey.create(Registries.DAMAGE_TYPE, IramskrMod.id("capsule_impact"));
    public static final ResourceKey<DamageType> BOOM_IMPACT =
            ResourceKey.create(Registries.DAMAGE_TYPE, IramskrMod.id("boom_impact"));
    public static final ResourceKey<DamageType> STANDARD_ISSUE_BLADE =
            ResourceKey.create(Registries.DAMAGE_TYPE, IramskrMod.id("standard_issue_blade"));
    public static final ResourceKey<DamageType> STANDARD_LOCK =
            ResourceKey.create(Registries.DAMAGE_TYPE, IramskrMod.id("standard_lock"));
    public static final ResourceKey<DamageType> STANDARD_REFLECT =
            ResourceKey.create(Registries.DAMAGE_TYPE, IramskrMod.id("standard_reflect"));
    public static final ResourceKey<DamageType> STIGMATA_PURSUIT =
            ResourceKey.create(Registries.DAMAGE_TYPE, IramskrMod.id("stigmata_pursuit"));
    public static final ResourceKey<DamageType> IRAMS =
            ResourceKey.create(Registries.DAMAGE_TYPE, IramskrMod.id("irms"));
    public static final ResourceKey<DamageType> STRUCTURAL_CORROSION =
            ResourceKey.create(Registries.DAMAGE_TYPE, IramskrMod.id("structural_corrosion"));

    public static DamageSource source(ServerLevel level, Entity direct, @Nullable Entity owner) {
        return source(level, CAPSULE_IMPACT, direct, owner);
    }

    public static DamageSource boom(ServerLevel level, Entity direct, @Nullable Entity owner) {
        return source(level, BOOM_IMPACT, direct, owner);
    }

    public static DamageSource blade(ServerLevel level, Entity direct, @Nullable Entity owner) {
        return source(level, STANDARD_ISSUE_BLADE, direct, owner);
    }

    public static DamageSource lock(ServerLevel level, Entity direct, @Nullable Entity owner) {
        return source(level, STANDARD_LOCK, direct, owner);
    }

    public static DamageSource reflect(ServerLevel level, Entity direct, @Nullable Entity owner) {
        return source(level, STANDARD_REFLECT, direct, owner);
    }

    public static DamageSource pursuit(ServerLevel level, Entity direct, @Nullable Entity owner) {
        return source(level, STIGMATA_PURSUIT, direct, owner);
    }

    public static DamageSource irms(ServerLevel level, @Nullable Entity direct, @Nullable Entity owner) {
        return source(level, IRAMS, direct, owner);
    }

    public static DamageSource neutralIrms(ServerLevel level) {
        Holder<DamageType> holder = level.registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(IRAMS);
        return new DamageSource(holder, null, null);
    }

    public static DamageSource corrosion(ServerLevel level, @Nullable Entity direct, @Nullable Entity owner) {
        return source(level, STRUCTURAL_CORROSION, direct, owner);
    }

    public static DamageSource neutralReflect(ServerLevel level) {
        Holder<DamageType> holder = level.registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(STANDARD_REFLECT);
        return new DamageSource(holder, null, null);
    }

    private static DamageSource source(ServerLevel level, ResourceKey<DamageType> type,
                                       Entity direct, @Nullable Entity owner) {
        Holder<DamageType> holder = level.registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(type);
        return new DamageSource(holder, direct, owner);
    }

    private TrueDamage() {
    }
}
