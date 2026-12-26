package com.curiats.iramskr.event;

import java.util.UUID;

import com.curiats.iramskr.Config;
import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.compat.CuriosBridge;
import com.curiats.iramskr.compat.PlayerEquipment;
import com.curiats.iramskr.network.ModNetwork;
import com.curiats.iramskr.registry.ModEffects;
import com.curiats.iramskr.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class StigmataEvents {
    private static final String TAG_STORED = "iramskr_stigmata_stored_damage";

    private static final String TAG_HATRED = "iramskr_stigmata_hatred";

    private static final String TAG_CURSE_OWNER = "iramskr_blasphemy_owner";

    private static final String TAG_CURSE_LOSS = "iramskr_blasphemy_max_loss";

    private static final UUID CURSE_LOSS_ID = UUID.fromString("c9a4b0e2-6c2f-4c2f-9c58-4f4a7b2e9d31");

    private static final int CURSE_THRESHOLD = 1000;

    private static volatile int clientHatred;

    public static int hatred(Player player) {
        return player == null ? 0 : Math.max(0, player.getPersistentData().getInt(TAG_HATRED));
    }

    public static int clientHatred() {
        return clientHatred;
    }

    public static void setClientHatred(int value) {
        clientHatred = Math.max(0, value);
    }

    public static boolean wearing(Player player) {
        return player != null && !CuriosBridge.findEquipped(player, ModItems.STIGMATA_VISCERANATHE.get()).isEmpty();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurtConversion(LivingHurtEvent event) {
        if (event.isCanceled() || event.getEntity().level().isClientSide) {
            return;
        }
        Entity source = event.getSource().getEntity();
        LivingEntity victim = event.getEntity();
        if (source instanceof LivingEntity attacker && attacker != victim
                && !(attacker instanceof Player)
                && attacker.hasEffect(ModEffects.BLASPHEMOUS_COMPENSATION.get())) {
            event.setCanceled(true);
            loseMaxHealth(attacker, event.getAmount());
            if (victim instanceof ServerPlayer player && wearing(player)
                    && hatred(player) >= CURSE_THRESHOLD) {
                ensurePlayerCurse(player);
            }
            return;
        }
        if (victim instanceof ServerPlayer player && wearing(player)
                && hatred(player) >= CURSE_THRESHOLD
                && source instanceof LivingEntity attacker && attacker != victim) {
            event.setCanceled(true);
            ensurePlayerCurse(player);
            if (!(attacker instanceof Player)) {
                attachAttacker(player, attacker);
                loseMaxHealth(attacker, event.getAmount());
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFinalDamage(LivingDamageEvent event) {
        if (event.isCanceled() || event.getEntity().level().isClientSide) {
            return;
        }
        LivingEntity target = event.getEntity();
        if (target instanceof ServerPlayer player && !equipmentHandles(player)) {
            event.setAmount(amplifyFinalDamage(player, event));
        }
        Entity source = event.getSource().getEntity();
        if (source instanceof ServerPlayer player && source != target && wearing(player)) {
            addAttackBonus(player, event);
        }
    }

    public static float amplifyFinalDamage(ServerPlayer player, LivingDamageEvent event) {
        float original = event.getAmount();
        if (!wearing(player) || original <= 0.0F || player.isDeadOrDying()) {
            return original;
        }
        int oldHatred = hatred(player);
        float scaled = (float) (original * (1.0D + Math.floorDiv(oldHatred, 100)));
        CompoundTag data = player.getPersistentData();
        double stored = data.getDouble(TAG_STORED) + original * 0.5D;
        int nextHatred = Math.max(oldHatred, (int) Math.floor(stored / 10.0D));
        data.putDouble(TAG_STORED, stored);
        data.putInt(TAG_HATRED, nextHatred);
        if (nextHatred != oldHatred) {
            sync(player);
        }
        if (nextHatred >= CURSE_THRESHOLD) {
            ensurePlayerCurse(player);
            Entity source = event.getSource().getEntity();
            if (source instanceof LivingEntity attacker && attacker != player
                    && !(attacker instanceof Player)) {
                attachAttacker(player, attacker);
            }
        }
        return scaled;
    }

    private static void addAttackBonus(ServerPlayer player, LivingDamageEvent event) {
        int hatred = hatred(player);
        if (hatred <= 0) {
            return;
        }
        double mainHand = mainHandAttack(player);
        if (mainHand <= 0.0D) {
            return;
        }
        double factor = CuriosBridge.curioAttackFactor(player, mainHand);
        double bonus = hatred * 0.5D * mainHand * factor;
        if (!Double.isFinite(bonus) || bonus <= 0.0D) {
            return;
        }
        double total = event.getAmount() + bonus;
        event.setAmount((float) Math.min(Float.MAX_VALUE, total));
    }

    private static double mainHandAttack(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            return 0.0D;
        }
        double addition = 0.0D;
        double multiplyBase = 0.0D;
        double multiplyTotal = 1.0D;
        boolean found = false;
        for (AttributeModifier modifier : stack.getAttributeModifiers(EquipmentSlot.MAINHAND)
                .get(Attributes.ATTACK_DAMAGE)) {
            found = true;
            if (modifier.getOperation() == AttributeModifier.Operation.ADDITION) {
                addition += modifier.getAmount();
            } else if (modifier.getOperation() == AttributeModifier.Operation.MULTIPLY_BASE) {
                multiplyBase += modifier.getAmount();
            } else if (modifier.getOperation() == AttributeModifier.Operation.MULTIPLY_TOTAL) {
                multiplyTotal *= 1.0D + modifier.getAmount();
            }
        }
        if (!found) {
            return 0.0D;
        }
        double value = (1.0D + addition + multiplyBase) * multiplyTotal;
        return Math.max(0.0D, value);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHeal(LivingHealEvent event) {
        if (event.isCanceled() || event.getEntity().level().isClientSide
                || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        float missing = player.getMaxHealth() - player.getHealth();
        float healed = Math.min(event.getAmount(), missing);
        if (healed <= 0.0F) {
            return;
        }
        int oldHatred = hatred(player);
        if (oldHatred <= 0) {
            return;
        }
        int drop = Math.min(oldHatred, (int) Math.floor(healed * 10.0D));
        if (drop <= 0) {
            return;
        }
        int nextHatred = oldHatred - drop;
        CompoundTag data = player.getPersistentData();
        double stored = Math.max(0.0D,
                data.getDouble(TAG_STORED) - drop * 10.0D);
        data.putDouble(TAG_STORED, Math.max(stored, nextHatred * 10.0D));
        data.putInt(TAG_HATRED, nextHatred);
        sync(player);
        if (nextHatred < CURSE_THRESHOLD && player.hasEffect(ModEffects.BLASPHEMOUS_COMPENSATION.get())) {
            endCurseFor(player);
        }
    }

    @SubscribeEvent
    public static void onCurseRemoved(MobEffectEvent.Remove event) {
        if (event.getEffect() == ModEffects.BLASPHEMOUS_COMPENSATION.get()) {
            restoreMaxHealth(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || entity instanceof Player
                || !entity.hasEffect(ModEffects.BLASPHEMOUS_COMPENSATION.get())) {
            return;
        }
        MinecraftServer server = entity.level().getServer();
        UUID ownerId = ownerOf(entity);
        ServerPlayer owner = ownerId != null && server != null
                ? server.getPlayerList().getPlayer(ownerId) : null;
        if (owner == null || owner.isDeadOrDying() || !wearing(owner)
                || hatred(owner) < CURSE_THRESHOLD
                || !owner.hasEffect(ModEffects.BLASPHEMOUS_COMPENSATION.get())) {
            removeCurse(entity);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide
                || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        if (player.isSleeping()) {
            clearState(player);
            return;
        }
        if (player.hasEffect(ModEffects.BLASPHEMOUS_COMPENSATION.get())
                && (!wearing(player) || hatred(player) < CURSE_THRESHOLD || player.isDeadOrDying())) {
            endCurseFor(player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            clearState(player);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        CompoundTag oldData = event.getOriginal().getPersistentData();
        CompoundTag newData = event.getEntity().getPersistentData();
        for (String key : new String[]{TAG_STORED, TAG_HATRED}) {
            if (oldData.contains(key)) {
                newData.put(key, oldData.get(key).copy());
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || event.getEntity().level().isClientSide) {
            return;
        }
        LivingEntity dead = event.getEntity();
        if (!dead.hasEffect(ModEffects.BLASPHEMOUS_COMPENSATION.get())) {
            return;
        }
        if (dead instanceof ServerPlayer player) {
            endCurseFor(player);
            return;
        }
        UUID ownerId = ownerOf(dead);
        removeCurse(dead);
        if (ownerId != null && dead.level().getServer() != null) {
            ServerPlayer owner = dead.level().getServer().getPlayerList().getPlayer(ownerId);
            if (owner != null) {
                endCurseFor(owner);
            }
        }
    }

    private static boolean equipmentHandles(ServerPlayer player) {
        return Config.EQUIPMENT_SET_ENABLED.get() && PlayerEquipment.wearingFullSet(player);
    }

    private static UUID ownerOf(LivingEntity entity) {
        String value = entity.getPersistentData().getString(TAG_CURSE_OWNER);
        if (value.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static void sync(ServerPlayer player) {
        ModNetwork.syncStigmataHatred(player, hatred(player));
    }

    private static void clearState(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        boolean present = data.contains(TAG_STORED) || data.contains(TAG_HATRED)
                || player.hasEffect(ModEffects.BLASPHEMOUS_COMPENSATION.get());
        if (!present) {
            return;
        }
        data.remove(TAG_STORED);
        data.remove(TAG_HATRED);
        endCurseFor(player);
        sync(player);
    }

    private static void ensurePlayerCurse(ServerPlayer player) {
        ensureEffect(player);
    }

    private static void attachAttacker(ServerPlayer owner, LivingEntity attacker) {
        ensureEffect(attacker);
        attacker.getPersistentData().putString(TAG_CURSE_OWNER, owner.getUUID().toString());
    }

    private static void ensureEffect(LivingEntity entity) {
        if (entity.hasEffect(ModEffects.BLASPHEMOUS_COMPENSATION.get())) {
            return;
        }
        MobEffectInstance instance = new MobEffectInstance(
                ModEffects.BLASPHEMOUS_COMPENSATION.get(), Integer.MAX_VALUE, 0,
                false, true, true);
        entity.addEffect(instance);
        if (!entity.hasEffect(ModEffects.BLASPHEMOUS_COMPENSATION.get())) {
            entity.forceAddEffect(instance, null);
        }
    }

    private static void endCurseFor(ServerPlayer owner) {
        owner.removeEffect(ModEffects.BLASPHEMOUS_COMPENSATION.get());
        MinecraftServer server = owner.getServer();
        if (server == null) {
            return;
        }
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof LivingEntity living && living != owner
                        && owner.getUUID().equals(ownerOf(living))) {
                    removeCurse(living);
                }
            }
        }
    }

    private static void removeCurse(LivingEntity entity) {
        entity.removeEffect(ModEffects.BLASPHEMOUS_COMPENSATION.get());
        restoreMaxHealth(entity);
        entity.getPersistentData().remove(TAG_CURSE_OWNER);
    }

    private static void loseMaxHealth(LivingEntity entity, float amount) {
        if (entity instanceof Player || entity.level().isClientSide || amount <= 0.0F) {
            return;
        }
        AttributeInstance attribute = entity.getAttribute(Attributes.MAX_HEALTH);
        if (attribute == null) {
            return;
        }
        double loss = Math.min(amount, Math.max(0.0D, attribute.getValue() - 1.0D));
        if (loss <= 0.0D) {
            return;
        }
        CompoundTag data = entity.getPersistentData();
        double total = data.getDouble(TAG_CURSE_LOSS) + loss;
        data.putDouble(TAG_CURSE_LOSS, total);
        attribute.removeModifier(CURSE_LOSS_ID);
        attribute.addPermanentModifier(new AttributeModifier(CURSE_LOSS_ID,
                "iramskr:blasphemous_compensation", -total, AttributeModifier.Operation.ADDITION));
        if (entity.getHealth() > entity.getMaxHealth()) {
            entity.setHealth(entity.getMaxHealth());
        }
    }

    private static void restoreMaxHealth(LivingEntity entity) {
        AttributeInstance attribute = entity.getAttribute(Attributes.MAX_HEALTH);
        if (attribute != null) {
            attribute.removeModifier(CURSE_LOSS_ID);
        }
        entity.getPersistentData().remove(TAG_CURSE_LOSS);
    }

    private StigmataEvents() {
    }
}
