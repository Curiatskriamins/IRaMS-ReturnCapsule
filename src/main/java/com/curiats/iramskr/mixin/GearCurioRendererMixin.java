package com.curiats.iramskr.mixin;

import com.curiats.iramskr.compat.mobends.MobendsArmorHook;
import com.curiats.iramskr.compat.mobends.MobendsArmorPose;
import com.curiats.iramskr.compat.packengine.PackEngineRender;
import com.mojang.blaze3d.vertex.PoseStack;
import com.raiiiden.packengine.pack.definition.ArmorDefinition;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.SlotContext;

@Pseudo
@Mixin(targets = "com.raiiiden.fracturepoint.client.render.GearCurioRenderer", remap = false)
public class GearCurioRendererMixin {
    @Unique
    private MobendsArmorHook iramskr$hook;

    @Inject(method = "render", at = @At("HEAD"), require = 0)
    private void iramskr$bend(ItemStack stack, SlotContext context, PoseStack poseStack, RenderLayerParent<?, ?> parent,
                              MultiBufferSource buffer, int packedLight, float limbSwing, float limbSwingAmount,
                              float partialTick, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        EntityModel<?> model = parent.getModel();
        if (model instanceof HumanoidModel<?> humanoid) {
            iramskr$hook().begin(humanoid, MobendsArmorPose.poseCurrentFrame());
        }
    }

    @Inject(method = "render", at = @At("RETURN"), require = 0)
    private void iramskr$restore(ItemStack stack, SlotContext context, PoseStack poseStack, RenderLayerParent<?, ?> parent,
                                 MultiBufferSource buffer, int packedLight, float limbSwing, float limbSwingAmount,
                                 float partialTick, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        iramskr$hook().end(buffer);
    }

    @Redirect(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/raiiiden/packengine/client/armor/PackEngineArmorRenderer;renderWorn(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lcom/raiiiden/packengine/pack/definition/ArmorDefinition$Part;Lnet/minecraft/client/model/HumanoidModel;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"
            ),
            require = 0
    )
    private void iramskr$worn(ItemStack stack, LivingEntity entity, ArmorDefinition.Part part,
                              HumanoidModel<?> model, PoseStack poseStack, MultiBufferSource buffer,
                              int packedLight) {
        MobendsArmorHook hook = iramskr$hook();
        MultiBufferSource target = hook.capturing() ? hook.captureBuffer() : buffer;
        PackEngineRender.renderWorn(stack, entity, part, model, poseStack, target, packedLight);
    }

    @Unique
    private MobendsArmorHook iramskr$hook() {
        if (iramskr$hook == null) {
            iramskr$hook = new MobendsArmorHook();
        }
        return iramskr$hook;
    }

    private GearCurioRendererMixin() {
    }
}
