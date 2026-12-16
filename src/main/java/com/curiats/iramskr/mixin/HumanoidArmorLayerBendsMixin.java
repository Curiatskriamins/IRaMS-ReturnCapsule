package com.curiats.iramskr.mixin;

import com.curiats.iramskr.compat.mobends.MobendsArmorHook;
import com.curiats.iramskr.compat.mobends.MobendsArmorPose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.armortrim.ArmorTrim;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = HumanoidArmorLayer.class, remap = false)
public class HumanoidArmorLayerBendsMixin {
    private static final String RENDER_MODEL =
            "renderModel(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/item/ArmorItem;Lnet/minecraft/client/model/Model;ZFFFLnet/minecraft/resources/ResourceLocation;)V";
    private static final String RENDER_TRIM =
            "renderTrim(Lnet/minecraft/world/item/ArmorMaterial;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/item/armortrim/ArmorTrim;Lnet/minecraft/client/model/Model;Z)V";
    private static final String RENDER_GLINT =
            "renderGlint(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/model/Model;)V";

    @Unique
    private MobendsArmorHook iramskr$hook;

    @Inject(method = RENDER_MODEL, at = @At("HEAD"), require = 0)
    private void iramskr$bendModel(PoseStack poseStack, MultiBufferSource buffer, int packedLight, ArmorItem armorItem,
                                   Model model, boolean hasFoil, float red, float green, float blue,
                                   ResourceLocation texture, CallbackInfo ci) {
        iramskr$begin(model);
    }

    @Inject(method = RENDER_MODEL, at = @At("RETURN"), require = 0)
    private void iramskr$endModel(PoseStack poseStack, MultiBufferSource buffer, int packedLight, ArmorItem armorItem,
                                  Model model, boolean hasFoil, float red, float green, float blue,
                                  ResourceLocation texture, CallbackInfo ci) {
        iramskr$hook().end(buffer);
    }

    @Inject(method = RENDER_TRIM, at = @At("HEAD"), require = 0)
    private void iramskr$bendTrim(ArmorMaterial material, PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                  ArmorTrim trim, Model model, boolean inner, CallbackInfo ci) {
        iramskr$begin(model);
    }

    @Inject(method = RENDER_TRIM, at = @At("RETURN"), require = 0)
    private void iramskr$endTrim(ArmorMaterial material, PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                 ArmorTrim trim, Model model, boolean inner, CallbackInfo ci) {
        iramskr$hook().end(buffer);
    }

    @Inject(method = RENDER_GLINT, at = @At("HEAD"), require = 0)
    private void iramskr$bendGlint(PoseStack poseStack, MultiBufferSource buffer, int packedLight, Model model,
                                   CallbackInfo ci) {
        iramskr$begin(model);
    }

    @Inject(method = RENDER_GLINT, at = @At("RETURN"), require = 0)
    private void iramskr$endGlint(PoseStack poseStack, MultiBufferSource buffer, int packedLight, Model model,
                                  CallbackInfo ci) {
        iramskr$hook().end(buffer);
    }

    @Unique
    private void iramskr$begin(Model model) {
        if (model instanceof HumanoidModel<?> humanoid && MobendsArmorHook.selfRendering(model.getClass())) {
            iramskr$hook().begin(humanoid, MobendsArmorPose.poseCurrentFrame());
        }
    }

    @Unique
    private MobendsArmorHook iramskr$hook() {
        if (iramskr$hook == null) {
            iramskr$hook = new MobendsArmorHook();
        }
        return iramskr$hook;
    }

    private HumanoidArmorLayerBendsMixin() {
    }
}
