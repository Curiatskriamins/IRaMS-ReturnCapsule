package com.curiats.iramskr.client;

import java.util.Locale;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.event.InhibitorRemains;
import com.curiats.iramskr.item.AdvancedDaggerItem;
import com.curiats.iramskr.registry.ModItems;
import com.curiats.iramskr.util.Pets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID,
        value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class InhibitorAimAssist {
    private static final float SWORD_YAW_STEP = 40.0F;

    private static final float SWORD_PITCH_STEP = 24.0F;

    private static final float GUN_YAW_STEP = 55.0F;

    private static final float GUN_PITCH_STEP = 32.0F;

    private static final float BOW_YAW_STEP = 45.0F;

    private static final float BOW_PITCH_STEP = 26.0F;

    private static final double SWORD_RANGE = 10.0D;

    private static final double GUN_RANGE = 32.0D;

    private static final double BOW_RANGE = 32.0D;

    private static final double DAGGER_RANGE = 24.0D;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.screen != null || player.isSpectator()
                || !minecraft.options.keyShift.isDown()
                || !InhibitorRemains.isActive(player)) {
            return;
        }
        ItemStack main = player.getMainHandItem();
        boolean usingBow = player.isUsingItem()
                && (main.is(Items.BOW) || main.is(Items.CROSSBOW));
        if (usingBow) {
            LivingEntity target = findTarget(player, BOW_RANGE, true);
            if (target != null) {
                aimAt(player, headPoint(target), BOW_YAW_STEP, BOW_PITCH_STEP);
            }
            return;
        }
        boolean sword = main.is(ModItems.STANDARD_ISSUE_SWORD.get());
        boolean gun = isGun(main);
        boolean corrosionDagger = main.getItem() instanceof AdvancedDaggerItem
                && AdvancedDaggerItem.corrosionMode(main);
        if (!sword && !gun && !corrosionDagger) {
            return;
        }
        if (gun) {
            LivingEntity target = findTarget(player, GUN_RANGE, true);
            if (target != null) {
                aimAt(player, headPoint(target), GUN_YAW_STEP, GUN_PITCH_STEP);
            }
            return;
        }
        double range = corrosionDagger ? DAGGER_RANGE : SWORD_RANGE;
        LivingEntity target = findTarget(player, range, false);
        if (target != null) {
            aimAt(player, target.getBoundingBox().getCenter(), SWORD_YAW_STEP, SWORD_PITCH_STEP);
        }
    }

    private static boolean isGun(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && id.getNamespace().toLowerCase(Locale.ROOT).contains("tacz");
    }

    private static Vec3 headPoint(LivingEntity target) {
        return new Vec3(target.getX(), target.getY() + target.getEyeHeight(), target.getZ());
    }

    private static LivingEntity findTarget(LocalPlayer player, double range, boolean requireHeadLine) {
        AABB box = player.getBoundingBox().inflate(range);
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity candidate : player.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (candidate == player || candidate.isDeadOrDying() || !(candidate instanceof Enemy)
                    || Pets.isPet(candidate) || !player.hasLineOfSight(candidate)) {
                continue;
            }
            if (requireHeadLine && !clearTo(player, headPoint(candidate))) {
                continue;
            }
            double distance = candidate.distanceToSqr(player);
            if (distance <= range * range && distance < bestDistance) {
                best = candidate;
                bestDistance = distance;
            }
        }
        return best;
    }

    private static boolean clearTo(LocalPlayer player, Vec3 point) {
        HitResult hit = player.level().clip(new ClipContext(player.getEyePosition(), point,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS
                || hit.getLocation().distanceToSqr(point) < 1.0D;
    }

    private static void aimAt(LocalPlayer player, Vec3 point, float maxYawStep, float maxPitchStep) {
        double dx = point.x - player.getX();
        double dy = point.y - player.getEyeY();
        double dz = point.z - player.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float wantedYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0D);
        float wantedPitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.max(0.001D, horizontal))));
        float yaw = player.getYRot() + Mth.clamp(Mth.wrapDegrees(wantedYaw - player.getYRot()),
                -maxYawStep, maxYawStep);
        float pitch = Mth.clamp(player.getXRot() + Mth.clamp(wantedPitch - player.getXRot(),
                -maxPitchStep, maxPitchStep), -90.0F, 90.0F);
        player.setYRot(yaw);
        player.setXRot(pitch);
    }

    private InhibitorAimAssist() {
    }
}
