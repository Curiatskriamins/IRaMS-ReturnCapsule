package com.curiats.iramskr.client;

import com.curiats.iramskr.Config;
import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.compat.SporeHohlfresserOrderMark;
import com.curiats.iramskr.registry.ModEffects;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

public final class OrderMarkRender {
    public static final ResourceLocation TEXTURE =
            IramskrMod.id("textures/entity/order_mark_pale.png");

    private static final float SWIRL_SPEED = 0.01F;

    public static boolean isMarked(LivingEntity entity) {
        return entity.hasEffect(ModEffects.ORDER_MARK.get())
                || entity.hasEffect(ModEffects.ORDER_MARK_VISUAL.get())
                || SporeHohlfresserOrderMark.isPartOfMarked(entity);
    }

    public static RenderType renderType(LivingEntity entity, float partialTicks) {
        if (Config.ORDER_MARK_SOLID.get()) {
            return RenderType.entityTranslucentEmissive(TEXTURE);
        }
        float elapsed = entity.tickCount + partialTicks;
        float scrollU = elapsed * SWIRL_SPEED % 1.0F;
        float scrollV = elapsed * SWIRL_SPEED * 0.7F % 1.0F;
        return RenderType.energySwirl(TEXTURE, scrollU, scrollV);
    }

    private OrderMarkRender() {
    }
}
