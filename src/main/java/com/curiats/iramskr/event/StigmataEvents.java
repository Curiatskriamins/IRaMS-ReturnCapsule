package com.curiats.iramskr.event;

import java.util.UUID;

import com.curiats.iramskr.Config;
import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.compat.CuriosBridge;
import com.curiats.iramskr.compat.CurioAccess;
import com.curiats.iramskr.compat.PlayerEquipment;
import com.curiats.iramskr.network.ModNetwork;
import com.curiats.iramskr.registry.ModEffects;
import com.curiats.iramskr.registry.ModItems;
import com.curiats.iramskr.util.TrueDamage;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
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

    public static final int MAX_HATRED = 100_000;

    private static final double MAX_STORED = MAX_HATRED * 10.0D;

    private static final String TAG_DOWNED_PENDING_HATRED = "iramskr_downed_pending_hatred";

    private static final String TAG_DOWNED_PENDING_STORED = "iramskr_downed_pending_stored";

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
        return CurioAccess.isEquipped(player, ModItems.STIGMATA_VISCERANATHE.get());
    }

    public static int pursuitDurationTicks(Player player) {
        int base = ModEffects.PURSUIT_DURATION_TICKS;
        if (!wearing(player)) {
            return base;
        }
        int current = hatred(player);
        if (current < 100) {
            return base;
        }
        double extra = current * 0.05D * base;
        if (!Double.isFinite(extra) || extra <= 0.0D) {
            return base;
        }
        long total = base + Math.min(Integer.MAX_VALUE - base, (long) Math.floor(extra));
        return (int) Math.min(Integer.MAX_VALUE, total);
    }

    public static int addHatred(ServerPlayer player, int amount) {
        if (amount <= 0) {
            return hatred(player);
        }
        CompoundTag data = player.getPersistentData();
        int current = hatred(player);
        int next = (int) Math.min(MAX_HATRED, (long) current + amount);
        if (next == current) {
            return current;
        }
        data.putInt(TAG_HATRED, next);
        data.putDouble(TAG_STORED, Math.min(MAX_STORED,
                Math.max(data.getDouble(TAG_STORED), next * 10.0D)));
        sync(player);
        return next;
    }

    public static void onDownedMelee(ServerPlayer player, float amount) {
        if (amount <= 0.0F || !Float.isFinite(amount)) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        if (hatred(player) >= 100) {
            double converted = Math.min(MAX_HATRED, Math.floor(amount * 3.0D));
            if (converted > 0.0D) {
                long pending = data.getLong(TAG_DOWNED_PENDING_HATRED);
                data.putLong(TAG_DOWNED_PENDING_HATRED,
                        Math.min(MAX_HATRED, pending + (long) converted));
            }
        } else {
            double pending = data.getDouble(TAG_DOWNED_PENDING_STORED)
                    + Math.min(MAX_STORED, amount * 0.5D);
            if (Double.isFinite(pending) && pending > 0.0D) {
                data.putDouble(TAG_DOWNED_PENDING_STORED, Math.min(MAX_STORED, pending));
            }
        }
    }

    public static void applyDeferredDownedHatred(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        long pendingHatred = Math.max(0L, data.getLong(TAG_DOWNED_PENDING_HATRED));
        double pendingStored = data.getDouble(TAG_DOWNED_PENDING_STORED);
        if (!Double.isFinite(pendingStored) || pendingStored < 0.0D) {
            pendingStored = 0.0D;
        }
        data.remove(TAG_DOWNED_PENDING_HATRED);
        data.remove(TAG_DOWNED_PENDING_STORED);
        if (pendingHatred <= 0L && pendingStored <= 0.0D) {
            return;
        }
        int oldHatred = hatred(player);
        double stored = Math.min(MAX_STORED,
                Math.max(0.0D, data.getDouble(TAG_STORED)) + pendingStored);
        int next = Math.max(oldHatred, hatredFromStored(stored));
        if (pendingHatred > 0L) {
            next = (int) Math.min(MAX_HATRED, (long) next + Math.min(pendingHatred, MAX_HATRED));
        }
        data.putDouble(TAG_STORED, Math.min(MAX_STORED,
                Math.max(stored, next * 10.0D)));
        data.putInt(TAG_HATRED, next);
        sync(player);
    }

    public static void discardDeferredDownedHatred(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        data.remove(TAG_DOWNED_PENDING_HATRED);
        data.remove(TAG_DOWNED_PENDING_STORED);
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
            float amount = amplifyFinalDamage(player, event);
            event.setAmount(InhibitorRemains.applyPerSecondCap(player, amount));
        }
        Entity source = event.getSource().getEntity();
        if (source instanceof ServerPlayer player && source != target && wearing(player)) {
            addAttackBonus(player, event);
        }
    }

    public static float amplifyFinalDamage(ServerPlayer player, LivingDamageEvent event) {
        float original = event.getAmount();
        if (!wearing(player) || original <= 0.0F || !Float.isFinite(original)
                || player.isDeadOrDying() || excludedFromHatred(event.getSource())) {
            return original;
        }
        int oldHatred = hatred(player);
        float scaled = (float) Math.min(Float.MAX_VALUE,
                original * (1.0D + Math.floorDiv(oldHatred, 100)));
        CompoundTag data = player.getPersistentData();
        double stored = Math.min(MAX_STORED, data.getDouble(TAG_STORED) + original * 0.5D);
        int nextHatred = Math.max(oldHatred, hatredFromStored(stored));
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
        if (InhibitorRemains.isEquipped(player)) {
            scaled = InhibitorRemains.capStigmataHit(player, scaled);
            return InhibitorRemains.capSingleHit(player, scaled);
        }
        return scaled;
    }

    private static boolean excludedFromHatred(DamageSource source) {
        return source.is(DamageTypes.GENERIC_KILL) || source.is(DamageTypes.FELL_OUT_OF_WORLD);
    }

    private static int hatredFromStored(double stored) {
        if (!Double.isFinite(stored) || stored < 10.0D) {
            return 0;
        }
        return (int) Math.min(MAX_HATRED, Math.floor(stored / 10.0D));
    }

    private static void sanitizeHatred(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        int value = data.getInt(TAG_HATRED);
        double stored = data.getDouble(TAG_STORED);
        if (value < 0 || value > MAX_HATRED || !Double.isFinite(stored)
                || stored < 0.0D || stored > MAX_STORED) {
            clearState(player);
        }
    }

    private static void addAttackBonus(ServerPlayer player, LivingDamageEvent event) {
        if (event.getSource().is(TrueDamage.STIGMATA_PURSUIT)) {
            return;
        }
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
    public static void onPursuitBonusTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || entity instanceof Player || entity.isDeadOrDying()) {
            return;
        }
        CompoundTag data = entity.getPersistentData();
        long until = data.getLong(ModEffects.TAG_PURSUIT_UNTIL);
        if (until <= 0L) {
            return;
        }
        long now = entity.level().getGameTime();
        if (now > until) {
            data.remove(ModEffects.TAG_PURSUIT_UNTIL);
            return;
        }
        String ownerId = data.getString(ModEffects.TAG_PURSUIT_OWNER);
        if (ownerId.isEmpty() || !(entity.level() instanceof ServerLevel level)) {
            return;
        }
        ServerPlayer owner = null;
        try {
            owner = level.getServer().getPlayerList().getPlayer(UUID.fromString(ownerId));
        } catch (IllegalArgumentException exception) {
        }
        float damage = ModEffects.PURSUIT_TICK_DAMAGE;
        if (owner != null && wearing(owner)) {
            int ownerHatred = hatred(owner);
            if (ownerHatred >= 100) {
                double bonus = ownerHatred * 0.7D * ModEffects.PURSUIT_TICK_DAMAGE;
                if (Double.isFinite(bonus) && bonus > 0.0D) {
                    damage = (float) Math.min(Float.MAX_VALUE, damage + bonus);
                }
            }
        }
        entity.invulnerableTime = 0;
        float before = entity.getHealth();
        entity.hurt(owner != null
                ? TrueDamage.pursuit(level, owner, owner)
                : entity.damageSources().magic(), damage);
        if (entity.getHealth() >= before) {
            entity.setHealth(Math.max(0.0F, before - damage));
        }
        int activations = data.getInt(ModEffects.TAG_PURSUIT_ACTIVATIONS);
        int drain = Config.pursuitDrainPerTick();
        if (activations >= Config.pursuitDrainAfter() && drain > 0) {
            ModEffects.drainPursuitMaxHealth(entity, drain);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide
                || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        sanitizeHatred(player);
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
            sanitizeHatred(player);
            sync(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sanitizeHatred(player);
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
        data.remove(TAG_DOWNED_PENDING_HATRED);
        data.remove(TAG_DOWNED_PENDING_STORED);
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
