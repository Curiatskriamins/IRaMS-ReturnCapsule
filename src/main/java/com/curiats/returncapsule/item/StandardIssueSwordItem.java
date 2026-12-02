package com.curiats.returncapsule.item;

import com.curiats.returncapsule.entity.humanoid.NeutralHumanoid;
import com.curiats.returncapsule.registry.ModItems;
import com.curiats.returncapsule.util.HumanoidStorage;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class StandardIssueSwordItem extends SwordItem {
    private static final int ATTACK_DAMAGE = 26;

    private static final float ATTACK_SPEED = -2.2F;

    private static final double RELEASE_RANGE = 6.0D;

    public StandardIssueSwordItem(Item.Properties properties) {
        super(Tiers.NETHERITE, ATTACK_DAMAGE, ATTACK_SPEED, properties);
    }

    @Override
    public ItemStack getDefaultInstance() {
        return createStack();
    }

    public static ItemStack createStack() {
        ItemStack stack = new ItemStack(ModItems.STANDARD_ISSUE_SWORD.get());
        stack.getOrCreateTag().putBoolean("Unbreakable", true);
        return stack;
    }
}
