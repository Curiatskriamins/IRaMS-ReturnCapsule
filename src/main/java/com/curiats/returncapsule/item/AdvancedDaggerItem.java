package com.curiats.returncapsule.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.UUID;

/** Fast dagger: normal mode has the kill aura and neurotoxin; corrosion mode trades both for max health erosion. */
public class AdvancedDaggerItem extends Item {

    private static final String TAG_AURA = "KillAura";

    private static final String TAG_MODE = "DaggerMode";

    public static final int MODE_NORMAL = 0;

    public static final int MODE_CORROSION = 1;

    private static final UUID DAMAGE_ID = UUID.fromString("d1a2b3c4-1111-4222-8333-944455556666");

    private static final UUID SPEED_ID = UUID.fromString("d1a2b3c4-7777-4888-9999-aaaabbbbcccc");

    public AdvancedDaggerItem(Properties properties) {
        super(properties);
    }

    public static int mode(ItemStack stack) {
        if (!stack.hasTag()) {
            return MODE_NORMAL;
        }
        return stack.getTag().getInt(TAG_MODE);
    }

    public static boolean corrosionMode(ItemStack stack) {
        return mode(stack) == MODE_CORROSION;
    }

    public static boolean auraEnabled(ItemStack stack) {
        if (corrosionMode(stack)) {
            return false;
        }
        if (!stack.hasTag() || !stack.getTag().contains(TAG_AURA)) {
            return true;
        }
        return stack.getTag().getBoolean(TAG_AURA);
    }

    public static void toggleAura(ItemStack stack) {
        stack.getOrCreateTag().putBoolean(TAG_AURA, !auraEnabled(stack));
    }

    /** Switches the mode. The aura setting is left untouched, so it comes back when returning to normal mode. */
    public static void switchMode(ItemStack stack) {
        int next = corrosionMode(stack) ? MODE_NORMAL : MODE_CORROSION;
        stack.getOrCreateTag().putInt(TAG_MODE, next);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && hand == InteractionHand.MAIN_HAND) {
            switchMode(stack);
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null && !context.getLevel().isClientSide
                && context.getHand() == InteractionHand.MAIN_HAND) {
            switchMode(player.getItemInHand(context.getHand()));
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        boolean corrosion = corrosionMode(stack);
        tooltip.add(Component.translatable(corrosion
                        ? "tooltip.returncapsule.dagger_mode_corrosion"
                        : "tooltip.returncapsule.dagger_mode_normal")
                .withStyle(corrosion ? ChatFormatting.DARK_GREEN : ChatFormatting.GRAY));
        if (corrosion) {
            tooltip.add(Component.translatable("tooltip.returncapsule.dagger_corrosion_1")
                    .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.returncapsule.dagger_corrosion_2")
                    .withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable(auraEnabled(stack)
                            ? "tooltip.returncapsule.dagger_aura_on"
                            : "tooltip.returncapsule.dagger_aura_off")
                    .withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("tooltip.returncapsule.dagger_switch_hint")
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) {
            return super.getDefaultAttributeModifiers(slot);
        }
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(DAMAGE_ID, "dagger_damage", 2.0D,
                AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(SPEED_ID, "dagger_speed", 1024.0D,
                AttributeModifier.Operation.ADDITION));
        return builder.build();
    }
}
