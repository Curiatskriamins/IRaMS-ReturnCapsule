package com.curiats.iramskr.registry;

import com.curiats.iramskr.IramskrMod;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, IramskrMod.MODID);

    public static final RegistryObject<SoundEvent> CAPSULE_IMPACT = SOUNDS.register("capsule_impact",
            () -> SoundEvent.createVariableRangeEvent(IramskrMod.id("capsule_impact")));

    public static final RegistryObject<SoundEvent> CAPSULE_OPEN = SOUNDS.register("capsule_open",
            () -> SoundEvent.createVariableRangeEvent(IramskrMod.id("capsule_open")));

    public static final RegistryObject<SoundEvent> MISSILE_LOCK = SOUNDS.register("missile_lock",
            () -> SoundEvent.createVariableRangeEvent(IramskrMod.id("missile_lock")));

    public static final RegistryObject<SoundEvent> BOOM_IMPACT = SOUNDS.register("boom_impact",
            () -> SoundEvent.createVariableRangeEvent(IramskrMod.id("boom_impact")));

    private ModSounds() {
    }
}
