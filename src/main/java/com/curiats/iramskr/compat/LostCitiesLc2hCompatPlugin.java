package com.curiats.iramskr.compat;

import java.util.List;
import java.util.Set;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Compatibility hooks for optional third-party Mixin conflicts.
 *
 * LC2H 4.3.1-LTS requires four IDimensionInfo.getWorld() calls in
 * LostCityTerrainFeature.generatePart, but LostCities 7.5.13 has three.
 * Supply one discarded lookup before LC2H binds its redirectors so the three
 * original calls are still redirected and the class can load.
 */
public final class LostCitiesLc2hCompatPlugin implements IMixinConfigPlugin {
    private static final Logger LOGGER = LoggerFactory.getLogger("iramskr");
    private static final String TARGET = "mcjty/lostcities/worldgen/LostCityTerrainFeature";
    private static final String DIMENSION_INFO = "mcjty/lostcities/worldgen/IDimensionInfo";
    private static final String PROVIDER_DESC = "Lmcjty/lostcities/worldgen/IDimensionInfo;";
    private static final String GET_WORLD_DESC = "()Lnet/minecraft/world/level/WorldGenLevel;";

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
        WinterPrecipitationCompat.relaxCurrentRequirements();
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass,
                         String mixinClassName, IMixinInfo mixinInfo) {
        if (!TARGET.equals(targetClass.name)) {
            return;
        }
        try {
            if (!iramskr$hasProvider(targetClass)) {
                return;
            }
            for (MethodNode method : targetClass.methods) {
                if (!"generatePart".equals(method.name)
                        || iramskr$countWorldLookups(method) != 3) {
                    continue;
                }
                InsnList prefix = new InsnList();
                prefix.add(new VarInsnNode(Opcodes.ALOAD, 0));
                prefix.add(new FieldInsnNode(Opcodes.GETFIELD, targetClass.name,
                        "provider", PROVIDER_DESC));
                prefix.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, DIMENSION_INFO,
                        "getWorld", GET_WORLD_DESC, true));
                prefix.add(new InsnNode(Opcodes.POP));
                method.instructions.insert(prefix);
                method.maxStack = Math.max(method.maxStack, 1);
                LOGGER.debug("[IRaMS] LC2H/LostCities compatibility: padded getWorld() call count in generatePart");
            }
        } catch (Throwable throwable) {
            LOGGER.warn("[IRaMS] LC2H/LostCities compatibility shim could not be applied", throwable);
        }
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass,
                          String mixinClassName, IMixinInfo mixinInfo) {
    }

    private static boolean iramskr$hasProvider(ClassNode targetClass) {
        for (FieldNode field : targetClass.fields) {
            if ("provider".equals(field.name) && PROVIDER_DESC.equals(field.desc)) {
                return true;
            }
        }
        return false;
    }

    private static int iramskr$countWorldLookups(MethodNode method) {
        int count = 0;
        for (AbstractInsnNode insn : method.instructions) {
            if (!(insn instanceof MethodInsnNode call)) {
                continue;
            }
            if (call.getOpcode() == Opcodes.INVOKEINTERFACE
                    && DIMENSION_INFO.equals(call.owner)
                    && "getWorld".equals(call.name)
                    && GET_WORLD_DESC.equals(call.desc)) {
                count++;
            }
        }
        return count;
    }
}
