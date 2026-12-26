package com.curiats.iramskr.entity.humanoid;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import javax.annotation.Nullable;

import com.curiats.iramskr.Config;
import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.nav.NavLod;
import com.curiats.iramskr.compat.tacz.TaczRifles;
import com.curiats.iramskr.compat.tacz.TaczShooter;
import com.curiats.iramskr.entity.BoomEntity;
import com.curiats.iramskr.compat.vehicle.VehicleDriverCompat;
import com.curiats.iramskr.compat.vehicle.VehicleGunner;
import com.curiats.iramskr.compat.vehicle.VehicleRider;
import com.curiats.iramskr.guard.damage.DamageLock;
import com.curiats.iramskr.registry.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

@SuppressWarnings({"deprecation", "this-escape"})
public class NeutralHumanoid extends PathfinderMob implements RangedAttackMob {
    public enum Stance {
        RANGED,
        MELEE
    }

    private static final int REGEN_INTERVAL = 20;

    private static final double OWNER_SEARCH_RADIUS = 256.0D;

    private static final double NEAREST_PLAYER_RADIUS = 32.0D;

    private static final double TARGET_SEARCH_RADIUS = 64.0D;

    private static final double ENGAGE_RADIUS = 48.0D;

    private static final double ASSIST_RADIUS = 96.0D;

    private static final int DESCENT_COOLDOWN_TICKS = 60;

    private static final int DESCENT_RETRY_COOLDOWN_TICKS = 40;

    private static final int LEAP_COOLDOWN_TICKS = 10;

    private static final int LEAP_RETRY_COOLDOWN_TICKS = 12;

    private static final float LOOK_AT_RANGE = 8.0F;

    private static final float AIM_TOLERANCE_YAW = 3.0F;

    private static final float AIM_TOLERANCE_PITCH = 4.0F;

    private static final float MIN_MEANINGFUL_HIT = 6.0F;

    private static final int HIT_GATE_TICKS = 4;

    private static final int LAST_STAND_GRACE = 60;

    private static final int LAST_STAND_COOLDOWN = 1800;

    private int lastStandUntil = -1;

    private int lastStandReadyAt;

    private int lastAcceptedHit = -100;

    private long budgetSecond = -1L;

    private float budgetTaken;

    private int leapCooldown;

    private boolean crawling;

    private long vehicleShotMillis;

    private boolean drivingVehicle;

    private boolean vehicleCombat;

    private static final double MAX_JUMP_REACH = 3.5D;

    private static final double MIN_JUMP_FORWARD = 0.26D;

    private static final double MAX_JUMP_FORWARD = 0.72D;

    private static final double JUMP_UP = 0.42D;

    private static final int LEAP_REACTION_GRACE = 30;

    private String parkourReason = "idle";

    private MoveState moveState = MoveState.IDLE;

    private static final int PATH_TTL_TICKS = 200;

    private static final double PATH_TARGET_SLACK = 4.0D;

    private int pathRequestTick = Integer.MIN_VALUE;

    private static final int ATTACK_ANIM_TICKS = 10;

    private int pathFailures;

    private int pathFailUntil;

    private double pathRequestX;

    private double pathRequestY;

    private double pathRequestZ;

    private int parkourBlocked;

    private double parkourGap = -1.0D;

    private double jumpDirX;

    private double jumpDirZ;

    private double jumpSpeed;

    private BlockPos jumpTarget;

    private double lastFallSpeed;

    private Vec3 lastPosition;

    private static final double DOWNED_PUSH_DISTANCE = 0.7D;

    private int downedTicks;

    private int downedCooldownUntil;

    private int farFromPlayerTicks;

    private int stuckBelowTicks;

    private int reactionGraceTicks;

    private static final int MOVE_INTERVAL = 10;

    private int moveCooldown;

    private int movePriority;

    private static final double DIRECT_RANGE = 20.0D;

    private double lastMoveX;

    private double lastMoveY;

    private double lastMoveZ;

    private boolean stillHeadingTo(double x, double y, double z) {
        if (this.getNavigation().getPath() == null || this.getNavigation().isDone()) {
            return false;
        }
        double dx = x - this.lastMoveX;
        double dy = y - this.lastMoveY;
        double dz = z - this.lastMoveZ;
        return dx * dx + dy * dy + dz * dz < 4.0D;
    }

    private HostileCluster cluster;

    private int clusterTicks;

    private int clusterEmptyChecks;

    private static final int CLUSTER_CHECK_TICKS = 20;

    private static final int CLUSTER_EMPTY_CHECKS = 5;

    private int platformY = Integer.MIN_VALUE;

    private static final int STUCK_TELEPORT_TICKS = 1200;

    private static final double LEASH_DISTANCE = 100.0D;

    private static final int LEASH_TICKS = 600;

    private static final int DOWNED_COOLDOWN = 120;

    private static final int DOWNED_TICKS = 100;

    private static final float DOWNED_MIN_DAMAGE = 30.0F;

    private static final double DOWNED_FALL_SPEED = 0.85D;

    private static final double DOWNED_FAST_SPEED = 0.85D;

    private boolean bypassProtections;

    private int meleeOnlyUntil;

    private boolean applyingHit;

    private boolean convertedHit;

    private LivingEntity lastAttacker;

    private int lastAttackerAt = -1000;

    private static final int ATTACKER_MEMORY_TICKS = 80;

    private static final double LONG_RANGE_HYSTERESIS = 8.0D;
    private static final double AIRBORNE_SWITCH_HEIGHT = 2.0D;

    private static final float SHIELD_BREAK_DAMAGE = 50.0F;

    private static final int BLADE_SKILL_INTERVAL = 200;

    private static final EntityDataAccessor<Integer> DATA_GRACE =
    SynchedEntityData.defineId(NeutralHumanoid.class,
    EntityDataSerializers.INT);

    private static final EntityDataAccessor<Boolean> DATA_LEAP =
    SynchedEntityData.defineId(NeutralHumanoid.class,
    EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICKS =
            SynchedEntityData.defineId(NeutralHumanoid.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Boolean> DATA_DOWNED =
    SynchedEntityData.defineId(NeutralHumanoid.class,
    EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Integer> DATA_ATTACK_SEQ =
    SynchedEntityData.defineId(NeutralHumanoid.class,
    EntityDataSerializers.INT);

    private static final float EYE_HEIGHT = 1.62F;

    private static final double SPRINT_DISTANCE = 20.0D;

    private static final double FOLLOW_RANGE = 64.0D;

    private static final String TAG_LONG_RANGED = "LongRangedWeapon";
    private static final String TAG_RANGED = "RangedWeapon";
    private static final String TAG_MELEE = "MeleeWeapon";
    private static final String TAG_STANCE = "Stance";

    private final HumanoidProfile profile;
    private final GunAim gunAim = new GunAim();
    private boolean loadoutLogged;

    private ItemStack rangedWeapon = ItemStack.EMPTY;

    private ItemStack longRangedWeapon = ItemStack.EMPTY;
    private ItemStack meleeWeapon = ItemStack.EMPTY;

    private ItemStack shield = ItemStack.EMPTY;

    private String lastOffhand = "";
    private Stance stance = Stance.RANGED;
    private String gunDebug = "idle";

    @Nullable
    private BlockPos destination;

    @Nullable
    private BlockPos home;

    private boolean followEnabled = true;

    @Nullable
    private UUID ownerUUID;

    @Nullable
    public UUID getOwnerUUID() {
        return this.ownerUUID;
    }

    public void setOwnerUUID(@Nullable UUID owner) {
        this.ownerUUID = owner;
    }

    public boolean isOwnedBy(Player player) {
        return this.ownerUUID != null && player != null && this.ownerUUID.equals(player.getUUID());
    }

    @Nullable
    private Player ownerPlayer() {
        if (this.ownerUUID == null || !(this.level() instanceof ServerLevel server)) {
            return null;
        }
        return server.getPlayerByUUID(this.ownerUUID);
    }

    private int shieldBreakTicks;

    private int shieldBreaks;

    private int regenCooldown = REGEN_INTERVAL;

    private int bladeSkillCooldown;

    private int bladeSkillUses;

    private boolean gunsIssued;

    private boolean usingLongGun;

    private boolean gunDrawn;

    private boolean holdsGun;
    private boolean holdsBlade;

    public NeutralHumanoid(EntityType<? extends NeutralHumanoid> type, Level level, HumanoidProfile profile) {
        super(type, level);
        this.profile = profile;
        this.moveControl = new HumanoidMoveControl(this);
        this.xpReward = 40;
        this.setPersistenceRequired();
        this.setDropChance(EquipmentSlot.MAINHAND, 1.0F);
        this.setDropChance(EquipmentSlot.OFFHAND, 1.0F);
        if (!level.isClientSide) {
            this.makeConversionImmune();
        }

        this.setMaxUpStep(1.0F);}

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level,
    DifficultyInstance difficulty,
    MobSpawnType spawnType,
    @Nullable SpawnGroupData spawnGroupData,
    @Nullable CompoundTag tag) {
        SpawnGroupData data =
        super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData, tag);
        this.refreshLoadout();
        return data;
    }

    public boolean isIndoors() {
        if (this.level().canSeeSky(this.blockPosition())) {
            return false;
        }
        int blocked = 0;
        BlockPos head = this.blockPosition().above();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            for (int step = 1; step <= 3; step++) {
                BlockPos probe = head.relative(direction, step);
                if (!this.level().getBlockState(probe).getCollisionShape(this.level(), probe).isEmpty()) {
                    blocked++;
                    break;
                }
            }
        }
        return blocked >= 3;
    }

    public void refreshLoadout() {
        if (this.level().isClientSide) {
            return;
        }
        boolean guns = HumanoidToggles.isEnabled(HumanoidToggles.Slot.RANGED)
        && this.profile.weapons().allowsGun();
        boolean blades = HumanoidToggles.isEnabled(HumanoidToggles.Slot.MELEE);
        if (!guns) {
            this.rangedWeapon = ItemStack.EMPTY;
            this.longRangedWeapon = ItemStack.EMPTY;
        } else if (this.rangedWeapon.isEmpty() && !this.gunsIssued) {
            this.rangedWeapon = HumanoidWeapons.startingGun(this.random);
            this.longRangedWeapon = HumanoidWeapons.startingLongGun(this.random);

            this.gunsIssued = true;

            }
        if (!blades) {
            this.meleeWeapon = ItemStack.EMPTY;
        } else if (this.meleeWeapon.isEmpty()) {
            this.meleeWeapon = HumanoidWeapons.startingMelee(this.profile, this.level(), this.random);
        }
        if (!HumanoidToggles.isEnabled(HumanoidToggles.Slot.ITEM)
        || !HumanoidToggles.isEnabled(HumanoidToggles.Slot.SHIELD)) {
            this.shield = ItemStack.EMPTY;
            this.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        } else if (this.shield.isEmpty()) {
            this.shield = HumanoidWeapons.builtinShield();
        }
        this.applyStance();
        this.logLoadout();
    }

    private void auditOffhand() {
        String now = describe(this.getOffhandItem());
        if (now.equals(this.lastOffhand)) {
            return;
        }
        this.lastOffhand = now;
        }

    private void logLoadout() {
        if (this.loadoutLogged) {
            return;
        }
        this.loadoutLogged = true;
        if (this.rangedWeapon.isEmpty() && this.profile.weapons().allowsGun()) {
            IramskrMod.LOGGER.warn("[humanoid] no usable TaCZ gun was available for {}; it will fight in melee",
            this.profile.id());
        }
    }

    private static String describe(ItemStack stack) {
        if (stack.isEmpty()) {
            return "none";
        }
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id == null ? stack.getItem().toString() : id.toString();
    }

    private void makeConversionImmune() {
        this.getPersistentData().putInt("srpcothimmunity", 1);
    }

    public HumanoidProfile profile() {
        return this.profile;
    }

    public GunAim gunAim() {
        return this.gunAim;
    }

    public static AttributeSupplier.Builder createAttributes(HumanoidProfile profile) {
        return PathfinderMob.createMobAttributes()
        .add(Attributes.MAX_HEALTH, profile.maxHealth())
        .add(Attributes.ARMOR, profile.armor())
        .add(Attributes.ARMOR_TOUGHNESS, profile.armorToughness())
        .add(Attributes.MOVEMENT_SPEED, HumanoidProfile.WALK_SPEED)
        .add(Attributes.ATTACK_SPEED, HumanoidProfile.PLAYER_ATTACK_SPEED)
        .add(Attributes.ATTACK_DAMAGE, 1.0D)

        .add(Attributes.FOLLOW_RANGE, FOLLOW_RANGE);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        if (Boolean.getBoolean("iramskr.vanillaNavigation")) {
            return super.createNavigation(level);
        }
        return new HumanoidNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));

        this.goalSelector.addGoal(2, new HumanoidCombatGoal(this));
        this.goalSelector.addGoal(3, new ShieldGoal(this));

        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, LOOK_AT_RANGE));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));

        this.goalSelector.addGoal(6, new HumanoidIdleGoal(this));
        this.targetSelector.addGoal(0, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(1, new HumanoidTargetGoal(this));
    }

    @Override
    public double getMeleeAttackRangeSqr(LivingEntity target) {
        double reach = HumanoidCombatRules.MELEE_REACH;
        return reach * reach;
    }

    public boolean wieldsGun() {
        return this.holdsGun;
    }

    public boolean wieldsBlade() {
        return this.holdsBlade;
    }

    public boolean holdsGun() {
        return this.holdsGun;
    }

    public boolean isRangedStance() {
        return this.stance == Stance.RANGED;
    }

    public boolean isMeleeStance() {
        return this.stance == Stance.MELEE;
    }

    private static String fireModeOf(ItemStack stack) {
        return stack.isEmpty() ? "none" : stack.getOrCreateTag().getString("GunFireMode");
    }

    private static final double GROUP_REGROUP_DISTANCE = 24.0D;

    private double distanceToNearestPlayerSqr() {
        Player player = this.ownerPlayer();
        if (player == null) {
            player = this.ownerUUID != null ? null : this.level().getNearestPlayer(this, OWNER_SEARCH_RADIUS);
        }
        return player == null ? Double.MAX_VALUE : this.distanceToSqr(player);
    }

    public boolean hasShield() {
        return HumanoidToggles.isEnabled(HumanoidToggles.Slot.ITEM)
        && HumanoidToggles.isEnabled(HumanoidToggles.Slot.SHIELD)
        && !this.shield.isEmpty();
    }

    public double weaponRange() {
        return this.holdsGun
        ? TaczRifles.effectiveRange(TaczRifles.gunType(this.getMainHandItem()))
        : 0.0D;
    }

    public double engagementRadiusFor(LivingEntity target) {
        double radius = HumanoidCombatRules.engagementRadius(target);
        return this.rangedWeapon.isEmpty() ? Math.min(radius, HumanoidCombatRules.MELEE_ENGAGEMENT) : radius;
    }

    private int descentCooldown;
    private BlockPos descentEdge;

    private void descendToward(BlockPos toward) {
        if (this.level().isClientSide) {
            return;
        }
        if (this.descentCooldown > 0) {
            this.descentCooldown--;
        }
        if (this.descentEdge != null) {
            double distance = this.position().distanceTo(Vec3.atCenterOf(this.descentEdge));
            if (distance < 1.6D) {
                BlockPos landing = this.descentEdge.below(2);
                double dx = landing.getX() + 0.5D - this.getX();
                double dz = landing.getZ() + 0.5D - this.getZ();
                double length = Math.sqrt(dx * dx + dz * dz);
                if (length > 1.0E-3D) {
                    this.setDeltaMovement(dx / length * 0.28D, 0.0D, dz / length * 0.28D);
                }
                this.descentEdge = null;
                this.descentCooldown = DESCENT_COOLDOWN_TICKS;
                return;
            }
            if (HumanoidPathBudget.tryConsume()) {
                this.getNavigation().moveTo(this.descentEdge.getX() + 0.5D, this.descentEdge.getY(),
                        this.descentEdge.getZ() + 0.5D, 1.3D);
            }
            return;
        }
        if (this.descentCooldown > 0) {
            return;
        }
        if (toward.getY() > this.blockPosition().getY() - 4) {
            return;
        }
        BlockPos spot = HumanoidTraversal.findDescentSpot(this.level(), this.blockPosition(), toward);
        if (spot != null) {
            this.descentEdge = spot;
        } else {
            this.descentCooldown = DESCENT_RETRY_COOLDOWN_TICKS;
        }
    }

    public boolean shouldHoldGun(double distance, double hysteresis) {
        if (this.isPassenger()) {
            return false;
        }
        if (this.rangedWeapon.isEmpty() || !HumanoidToggles.isEnabled(HumanoidToggles.Slot.RANGED)) {
            return false;
        }
        LivingEntity target = this.getTarget();
        if (target != null && targetAirborne(target)) {
            return true;
        }
        if (gunSuppressed()) {
            return false;
        }
        if (!HumanoidToggles.isEnabled(HumanoidToggles.Slot.MELEE)) {
            return true;
        }
        double keepGun = HumanoidCombatRules.MELEE_REACH;
        double drawGun = keepGun + Math.max(0.5D, hysteresis);
        return distance > (this.stance == Stance.RANGED ? keepGun : drawGun);
    }

    public boolean targetAirborne(LivingEntity target) {
        if (target instanceof FlyingMob || target.getY() - this.getY() > AIRBORNE_SWITCH_HEIGHT) {
            return true;
        }
        return !target.onGround();
    }

    public boolean aimingGun() {
        return this.holdsGun && this.getTarget() != null;
    }

    public void useStance(Stance next) {
        if (next == this.stance) {
            return;
        }
        this.stance = next;
        this.applyStance();
    }

    public boolean aimAtPoint(Vec3 point, float tolerance) {
        double dx = point.x - this.getX();
        double dz = point.z - this.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        double dy = point.y - this.getEyeY();
        if (steep(horizontal, dy)) {
            float desiredYaw = horizontal < 1.0E-4D
                    ? this.getYRot()
                    : (float) Math.toDegrees(Math.atan2(-dx, dz));
            float desiredPitch = horizontal < 1.0E-4D
                    ? (dy >= 0.0D ? -90.0F : 90.0F)
                    : (float) -Math.toDegrees(Math.atan2(dy, horizontal));
            this.setYRot(desiredYaw);
            this.yBodyRot = this.getYRot();
            this.setYHeadRot(this.getYRot());
            this.setXRot(desiredPitch);
            return true;
        }
        float desiredYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float desiredPitch = (float) -Math.toDegrees(Math.atan2(dy, horizontal));
        float yawDelta = Mth.wrapDegrees(desiredYaw - this.getYRot());
        float pitchDelta = Mth.wrapDegrees(desiredPitch - this.getXRot());
        this.setYRot(this.getYRot() + Mth.clamp(yawDelta, -14.0F, 14.0F));
        this.setXRot(this.getXRot() + Mth.clamp(pitchDelta, -12.0F, 12.0F));
        this.yBodyRot = this.getYRot();
        this.setYHeadRot(this.getYRot());
        return Math.abs(yawDelta) < tolerance && Math.abs(pitchDelta) < tolerance * 1.4F;
    }

    public boolean precisionWeapon() {
        String type = TaczRifles.gunType(this.getMainHandItem());
        return "sniper".equalsIgnoreCase(type) || "dmr".equalsIgnoreCase(type);
    }

    public boolean aimAt(LivingEntity target) {
        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        double dy = target.getEyeY() - this.getEyeY();
        if (steep(horizontal, dy)) {
            float desiredYaw = horizontal < 1.0E-4D
                    ? this.getYRot()
                    : (float) Math.toDegrees(Math.atan2(-dx, dz));
            float desiredPitch = horizontal < 1.0E-4D
                    ? (dy >= 0.0D ? -90.0F : 90.0F)
                    : (float) -Math.toDegrees(Math.atan2(dy, horizontal));
            this.setYRot(desiredYaw);
            this.yBodyRot = this.getYRot();
            this.setYHeadRot(this.getYRot());
            this.setXRot(desiredPitch);
            return true;
        }
        float desiredYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float desiredPitch = (float) -Math.toDegrees(Math.atan2(dy, horizontal));
        float yawDelta = Mth.wrapDegrees(desiredYaw - this.getYRot());
        float pitchDelta = Mth.wrapDegrees(desiredPitch - this.getXRot());
        this.setYRot(this.getYRot() + Mth.clamp(yawDelta, -10.0F, 10.0F));
        this.setXRot(this.getXRot() + Mth.clamp(pitchDelta, -8.0F, 8.0F));
        this.yBodyRot = this.getYRot();
        this.setYHeadRot(this.getYRot());
        return Math.abs(yawDelta) < AIM_TOLERANCE_YAW && Math.abs(pitchDelta) < AIM_TOLERANCE_PITCH;
    }

    private static boolean steep(double horizontal, double vertical) {
        return horizontal < 1.0E-4D || Math.abs(vertical) > horizontal * 5.0D;
    }

    public boolean fireGun(LivingEntity target) {
        if (friendlyOnLine(target)) {
            this.setGunDebug("friendly");
            return false;
        }        GunAim aim = this.gunAim;
        aim.track(target);
        double distance = Math.sqrt(this.distanceToSqr(target));
        aim.resolveExpired(this.level().getGameTime(), distance);
        boolean fired = TaczShooter.fire(this, target);
        this.setGunDebug(fired ? "fired" : "failed");
        if (!fired) {
            return false;
        }
        aim.onShot(target);
        return true;
    }

    public void suppressGunUntil(int tick) {
        this.meleeOnlyUntil = Math.max(this.meleeOnlyUntil, tick);
    }

    public boolean gunSuppressed() {
        return this.tickCount < this.meleeOnlyUntil;
    }

    public void setGunDebug(String value) {
        this.gunDebug = value;
    }

    private boolean friendlyOnLine(LivingEntity target) {
        Vec3 from = this.getEyePosition();
        Vec3 to = target.getEyePosition();
        Vec3 segment = to.subtract(from);
        double length = segment.length();
        if (length < 1.0E-3D) {
            return false;
        }
        double minAhead = Math.min(0.75D, length * 0.25D);
        for (Player player : this.level().getEntitiesOfClass(
        Player.class,
        this.getBoundingBox().inflate(length + 4.0D))) {
            if (player.isSpectator()) {
                continue;
            }
            if (player.getVehicle() != null) {
                if (this.distanceToSqr(player.getVehicle()) < length * length) {
                    return true;
                }
            }
            if (distanceToSegment(from, to, player.getEyePosition(), minAhead) < 1.2D) {
                return true;
            }
        }
        for (NeutralHumanoid other : this.level().getEntitiesOfClass(NeutralHumanoid.class,
        this.getBoundingBox().inflate(length + 4.0D))) {
            if (other != this && distanceToSegment(from, to, other.getEyePosition(), minAhead) < 1.2D) {
                return true;
            }
        }
        return false;
    }

    private static double distanceToSegment(Vec3 from,
            Vec3 to, Vec3 point, double minAhead) {
        Vec3 segment = to.subtract(from);
        double lengthSqr = segment.lengthSqr();
        if (lengthSqr < 1.0E-6D) {
            return point.distanceTo(from);
        }
        double raw = point.subtract(from).dot(segment) / lengthSqr;
        if (raw * Math.sqrt(lengthSqr) < minAhead) {
            return Double.MAX_VALUE;
        }
        double t = Mth.clamp(raw, 0.0D, 1.0D);
        return point.distanceTo(from.add(segment.scale(t)));
    }

    private void snapAim(LivingEntity target, GunAim aim, double distance) {
        double lead = aim.leadTicks(distance);
        double dx = target.getX() + target.getDeltaMovement().x * lead - this.getX();
        double dz = target.getZ() + target.getDeltaMovement().z * lead - this.getZ();
        double dy = target.getEyeY() + target.getDeltaMovement().y * lead - this.getEyeY();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        if (horizontal < 1.0E-4D) {
            return;
        }

        double yaw = Math.toDegrees(Math.atan2(-dx, dz)) + aim.yawBias();

        double pitch = -Math.toDegrees(Math.atan2(dy, horizontal)) - aim.pitchBias();

        this.setYHeadRot((float) yaw);
        if (this.getNavigation().isDone()) {
            this.setYRot((float) yaw);
            this.yBodyRot = (float) yaw;
        }
        this.setXRot((float) pitch);
    }

    private void applyStance() {
        if (this.isPassenger()) {
            return;
        }
        ItemStack desired = this.stance == Stance.RANGED
        ? this.rangedWeapon
        : HumanoidToggles.isEnabled(HumanoidToggles.Slot.MELEE) ? this.bestMeleeWeapon() : ItemStack.EMPTY;
        if (desired.isEmpty()) {
            desired = this.meleeWeapon;
        }
        if (this.stance == Stance.RANGED) {
            this.usingLongGun = false;
        }
        ItemStack current = this.getMainHandItem();
        if (!current.isEmpty() && !desired.isEmpty() && current.getItem() == desired.getItem()) {
            this.applyShieldSlot();
            return;
        }
        if (current.isEmpty() && desired.isEmpty()) {
            this.applyShieldSlot();
            return;
        }
        this.setItemSlot(EquipmentSlot.MAINHAND, desired.isEmpty() ? ItemStack.EMPTY : desired.copy());
        this.applyShieldSlot();
    }

    private void applyShieldSlot() {
        ItemStack desired = this.stance == Stance.MELEE ? this.shield : ItemStack.EMPTY;
        ItemStack current = this.getOffhandItem();
        if (current.isEmpty() && desired.isEmpty()) {
            return;
        }
        if (!current.isEmpty() && !desired.isEmpty() && current.getItem() == desired.getItem()) {
            return;
        }
        this.setItemSlot(EquipmentSlot.OFFHAND, desired.isEmpty() ? ItemStack.EMPTY : desired.copy());
    }

    private void forceMainHand(ItemStack stack) {
        this.setItemSlot(EquipmentSlot.MAINHAND, stack);
    }

    private ItemStack bestMeleeWeapon() {
        ItemStack best = ItemStack.EMPTY;
        for (ItemStack candidate : new ItemStack[]{this.meleeWeapon, this.rangedWeapon}) {
            if (candidate.isEmpty() || HumanoidWeapons.kindOf(candidate).isGun()) {
                continue;
            }
            if (HumanoidWeapons.dps(candidate) > HumanoidWeapons.dps(best)) {
                best = candidate;
            }
        }
        return best.isEmpty() ? HumanoidWeapons.builtinSword() : best;
    }

    @Override
    public void aiStep() {
        this.updateSwingTime();
        super.aiStep();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        if (this.entityData.get(DATA_ATTACK_TICKS) > 0) {
            this.entityData.set(DATA_ATTACK_TICKS, this.entityData.get(DATA_ATTACK_TICKS) - 1);
        }

        LivingEntity currentTarget = this.getTarget();
        if (currentTarget != null && !currentTarget.isAlive()) {
            this.setTarget(null);
            this.swinging = false;
            this.swingTime = 0;
            this.attackAnim = 0.0F;
            this.oAttackAnim = 0.0F;
        }

        LivingEntity held = this.getTarget();
        if (held != null && this.distanceToNearestPlayerSqr() > GROUP_REGROUP_DISTANCE * GROUP_REGROUP_DISTANCE) {
            this.setTarget(null);
        }
        if (this.lastPosition == null) {
            this.lastPosition = this.position();
        }
        if (this.onGround() && this.moveState == MoveState.LEAP) {
            this.moveState = MoveState.IDLE;
        }
        this.tickStuckRecovery();
        this.tickReturnToPlayer();
        VehicleRider.tick(this);
        VehicleGunner.tick(this);
        HumanoidSkills.tick(this);
        VehicleDriverCompat.tick(this);
        if (!this.level().isClientSide && this.entityData.get(DATA_GRACE) > 0) {
            this.entityData.set(DATA_GRACE, this.entityData.get(DATA_GRACE) - 1);
        }
        this.tickLeapFlag();
        if (this.moveCooldown > 0) {
            this.moveCooldown--;
        } else {
            this.movePriority = 0;
        }
        this.tickClusters();
        this.tickPlatformState();
        this.tickCrawl();
        this.tickLaneCentering();
        this.tickClimb();
        this.tickParkour();
        this.tickDowned();
        this.applyMovementReactions();
        this.tickLeapSteer();
        this.updateSprint();
        if (this.bladeSkillCooldown > 0) {
            this.bladeSkillCooldown--;
        }
        if (this.shieldBreakTicks > 0) {
            this.shieldBreakTicks--;
            if (this.shieldBreakTicks == 0) {
                }
        }
        this.auditOffhand();
        LivingEntity descentGoal = this.getTarget();
        if (descentGoal == null) {
            Player nearest = this.level().getNearestPlayer(this, NEAREST_PLAYER_RADIUS);
            if (nearest != null) {
                descentGoal = nearest;
            }
        }
        if (descentGoal != null) {
            this.descendToward(descentGoal.blockPosition());
        }
        TaczShooter.tick(this);
        if (--this.regenCooldown > 0) {
            return;
        }
        this.regenCooldown = REGEN_INTERVAL;
        if (this.isAlive() && this.getHealth() < this.getMaxHealth()) {
            this.heal((float) this.profile.regenPerSecond());
        }
    }

    private void updateSprint() {
        LivingEntity target = this.getTarget();
        double stopDistance = this.holdsGun() ? Math.max(SPRINT_DISTANCE, this.weaponRange()) : SPRINT_DISTANCE;
        boolean chasing = target != null && this.distanceToSqr(target) > stopDistance * stopDistance;

        boolean catchingUp = target == null && this.isFollowEnabled() && this.isFarFromPlayer();

        boolean sprint = (chasing || catchingUp) && !this.getNavigation().isDone();
        if (sprint != this.isSprinting()) {
            this.setSprinting(sprint);
        }
    }

    private boolean isFarFromPlayer() {
        Player player = this.level().getNearestPlayer(this, CATCH_UP_DISTANCE);
        return player == null || this.distanceToSqr(player) > CATCH_UP_DISTANCE * CATCH_UP_DISTANCE;
    }

    private static final double CATCH_UP_DISTANCE = 16.0D;

    public boolean isGunDrawn() {
        return this.gunDrawn;
    }

    public void setGunDrawn(boolean drawn) {
        this.gunDrawn = drawn;
    }

    public void equipFixedLoadout() {
        this.meleeWeapon = HumanoidWeapons.builtinSword();
        this.rangedWeapon = HumanoidWeapons.startingGun(this.random);
        this.longRangedWeapon = HumanoidWeapons.startingLongGun(this.random);
        if (this.rangedWeapon.isEmpty()) {
            this.rangedWeapon = HumanoidWeapons.startingLongGun(this.random);
        }
        if (this.longRangedWeapon.isEmpty()) {
            this.longRangedWeapon = HumanoidWeapons.startingGun(this.random);
        }
        this.stance = Stance.MELEE;
        this.forceMainHand(this.meleeWeapon.copy());
        this.setItemSlot(EquipmentSlot.OFFHAND, HumanoidWeapons.builtinShield());
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
        if (slot == EquipmentSlot.MAINHAND) {
            if (this.tickCount > 0 && !this.level().isClientSide) {
                ResourceLocation before =
                TaczRifles.gunId(this.getMainHandItem());
                ResourceLocation after =
                TaczRifles.gunId(stack);
                if (before != null && after != null && !before.equals(after)) {
                    }
            }
            WeaponKind kind = HumanoidWeapons.kindOf(stack);
            this.gunDrawn = false;
            this.holdsGun = kind.isGun();
            this.holdsBlade = kind.isBlade();
            if (!this.holdsGun && this.level() != null && !this.level().isClientSide && this.tickCount > 0) {
                TaczShooter.aimOff(this);
            }
        }
        super.setItemSlot(slot, stack);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide || this.isInvulnerableTo(source)) {
            return false;
        }
        if (this.isDowned()) {
            return false;
        }
        if (source.is(DamageTypes.EXPLOSION)
        || source.is(DamageTypes.PLAYER_EXPLOSION)) {
            this.knockDown(DOWNED_TICKS);
        }
        if (this.tickCount < this.lastStandUntil) {
            return false;
        }
        if (isFriendlySource(source)) {
            return false;
        }

        if (source.getEntity() instanceof LivingEntity attacker) {
            this.rememberAttacker(attacker);
        }

        if (isCreativeSource(source)) {
            this.bypassProtections = true;
            try {
                return super.hurt(source, amount);
            } finally {
                this.bypassProtections = false;
            }
        }

        if (this.blocksWithShield(source)) {
            boolean breaking = amount > SHIELD_BREAK_DAMAGE;
            if (breaking) {
                this.breakShield();
            }
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
            breaking ? SoundEvents.SHIELD_BREAK : SoundEvents.SHIELD_BLOCK,
            SoundSource.HOSTILE, 0.8F, 1.0F);
            return false;
        }

        if (amount < MIN_MEANINGFUL_HIT && !this.convertedHit
        && !source.is(DamageTypes.MAGIC)) {
            return false;
        }

        if (!source.is(DamageTypes.MAGIC)) {
            int now = this.tickCount;
            if (now - this.lastAcceptedHit < HIT_GATE_TICKS) {
                return false;
            }
            this.lastAcceptedHit = now;
        }
        float reduced = amount * (1.0F - (float) this.profile.damageReduction());

        if (!source.is(DamageTypes.MAGIC)) {
            reduced = Math.min(reduced, this.getMaxHealth() * Config.HUMANOID_HIT_CAP_FRACTION.get().floatValue());

            long second = this.tickCount / 20L;
            if (second != this.budgetSecond) {
                this.budgetSecond = second;
                this.budgetTaken = 0.0F;
            }
            float budget = this.getMaxHealth() * Config.HUMANOID_SECOND_CAP_FRACTION.get().floatValue() - this.budgetTaken;
            if (budget <= 0.0F) {
                return false;
            }
            if (reduced > budget) {
                reduced = budget;
            }
            this.budgetTaken += reduced;
        }
        if (reduced <= 0.0F) {
            return false;
        }

        if (!this.bypassProtections && this.tickCount >= this.lastStandReadyAt
        && this.getHealth() - reduced <= 0.0F && reduced < this.getMaxHealth()) {
            this.setHealth(1.0F);
            this.lastStandUntil = this.tickCount + LAST_STAND_GRACE;
            this.lastStandReadyAt = this.tickCount + LAST_STAND_COOLDOWN;
            return true;
        }
        this.applyingHit = true;
        boolean hurt;
        try {
            hurt = super.hurt(source, reduced);
        } finally {
            this.applyingHit = false;
        }
        if (hurt && source.getEntity() instanceof LivingEntity attacker) {
            HumanoidSquad.report(this.level(), attacker);
        }
        return hurt;
    }

    public void suppressReactions(int ticks) {
        if (!this.level().isClientSide) {
            this.entityData.set(DATA_GRACE, Math.max(this.entityData.get(DATA_GRACE), ticks));
        }
        this.reactionGraceTicks = Math.max(this.reactionGraceTicks, ticks);
    }

    private void applyMovementReactions() {
        if (this.level().isClientSide) {
            return;
        }
        if (this.isPassenger()) {
            this.lastPosition = this.position();
            this.lastFallSpeed = 0.0D;
            return;
        }
        if (this.reactionGraceTicks > 0) {
            this.reactionGraceTicks--;
            this.lastPosition = this.position();
            this.lastFallSpeed = 0.0D;
            return;
        }
        double moved = this.position().subtract(this.lastPosition).horizontalDistance();
        this.lastPosition = this.position();
        if (this.isDowned()) {
            return;
        }
        boolean grounded = this.onGround();
        if (grounded) {
            if (this.lastFallSpeed > DOWNED_FALL_SPEED) {
                this.knockDown(DOWNED_TICKS);
            }
            this.lastFallSpeed = 0.0D;
        } else {
            double falling = -this.getDeltaMovement().y;
            if (falling > this.lastFallSpeed) {
                this.lastFallSpeed = falling;
            }
        }
        if (this.getDeltaMovement().horizontalDistance() > DOWNED_FAST_SPEED
        || (moved > DOWNED_PUSH_DISTANCE && this.getNavigation().isDone())) {
            this.knockDown(DOWNED_TICKS);
        }
    }

    private void applyReactions(DamageSource source, float amount) {
        if (this.level().isClientSide || !this.isDownedCandidate(amount)) {
            return;
        }
        boolean heavy = amount >= DOWNED_MIN_DAMAGE
        || source.is(DamageTypes.LIGHTNING_BOLT)
        || source.is(DamageTypes.FALLING_BLOCK)
        || source.is(DamageTypes.EXPLOSION);
        if (heavy) {
            this.knockDown(DOWNED_TICKS);
        }
    }

    private boolean isDownedCandidate(float amount) {
        return amount > 0.0F;
    }

    public boolean teleportGrace() {
        return this.entityData.get(DATA_GRACE) > 0;
    }

    public boolean isLeaping() {
        return this.entityData.get(DATA_LEAP);
    }

    public boolean gapToward(LivingEntity entity) {
        double dx = entity.getX() - this.getX();
        double dz = entity.getZ() - this.getZ();
        return HumanoidTraversal.planJump(this.level(), this.blockPosition(), dx, dz, 7) != null;
    }

    public boolean isDownedSynced() {
        return this.entityData.get(DATA_DOWNED);
    }

    private BlockPos intendedStep() {
        if (!(this.getNavigation() instanceof GroundPathNavigation ground)) {
            return null;
        }
        Path path = ground.getPath();
        if (path == null || path.isDone()) {
            return null;
        }
        return path.getNextNodePos();
    }

    private Vec3 intendedDirection() {
        LivingEntity goal = this.getTarget();
        if (goal == null) {
            goal = this.level().getNearestPlayer(this, TARGET_SEARCH_RADIUS);
        }
        if (goal == null) {
            Vec3 motion = this.getDeltaMovement();
            if (motion.horizontalDistanceSqr() < 1.0E-4D) {
                return null;
            }
            return new Vec3(motion.x, 0.0D, motion.z).normalize();
        }
        double dx = goal.getX() - this.getX();
        double dz = goal.getZ() - this.getZ();
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 0.5D) {
            return null;
        }
        return new Vec3(dx / length, 0.0D, dz / length);
    }

    public boolean onHighPlatform() {
        return this.platformY != Integer.MIN_VALUE;
    }

    public int platformY() {
        return this.platformY;
    }

    public HostileCluster cluster() {
        return this.cluster;
    }

    public Vec3 aimPointFor(LivingEntity target) {
        if (this.cluster != null && this.cluster.contains(target)) {
            return this.cluster.center();
        }
        return new Vec3(target.getX(), target.getEyeY(), target.getZ());
    }

    private void tickClusters() {
        if (this.level().isClientSide) {
            return;
        }
        if (this.getTarget() == null) {
            this.cluster = null;
            this.clusterEmptyChecks = 0;
            return;
        }
        if (this.clusterTicks > 0) {
            this.clusterTicks--;
            return;
        }
        this.clusterTicks = CLUSTER_CHECK_TICKS;
        if (this.cluster != null) {
            int members = HostileCluster.countInside(this.level(), this.cluster.box());
            if (members > 0) {
                this.clusterEmptyChecks = 0;
                return;
            }
            if (++this.clusterEmptyChecks < CLUSTER_EMPTY_CHECKS) {
                return;
            }
            this.cluster = null;
            this.clusterEmptyChecks = 0;
        }
        this.cluster = HostileCluster.build(this.level(), this.position(), 64.0D, this);
    }

    public String debugState() {
        Path path = this.getNavigation().getPath();
        String node = "none";
        if (path != null && !path.isDone()) {
            int index = path.getNextNodeIndex();
            if (index >= 0 && index < path.getNodeCount()) {
                Node next = path.getNode(index);
                node = next.x + "," + next.y + "," + next.z;
            }
        }
        return "pos=" + this.blockPosition()
        + " navDone=" + this.getNavigation().isDone()
        + " node=" + node
        + " leapCd=" + this.leapCooldown
        + " ground=" + this.onGround()
        + " moveCd=" + this.moveCooldown + " prio=" + this.movePriority
        + " state=" + this.moveState
        + " swinging=" + this.swinging + "/" + this.swingTime
        + " attackTicks=" + this.entityData.get(DATA_ATTACK_TICKS)
        + " anim=" + String.format(java.util.Locale.ROOT, "%.2f", this.attackAnim)
        + " aggressive=" + this.isAggressive()
        + " target=" + (this.getTarget() == null ? "none" : this.getTarget().getType().toString())
        + " gun=" + this.gunDebug
        + " parkour=" + this.parkourReason + "/" + Math.round(this.parkourGap)
        + " platform=" + this.platformY
        + " combat=" + this.vehicleCombat
        + " | " + VehicleGunner.describe(this)
        + " | " + VehicleDriverCompat.describeDriver(this);
    }

    public boolean walkDirect(double x, double y, double z, double speed) {
        if (!this.onGround() || this.isPassenger() || this.isDowned()) {
            return false;
        }
        double dx = x - this.getX();
        double dz = z - this.getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);
        if (flat > DIRECT_RANGE || flat < 0.3D) {
            return false;
        }
        if (!this.clearStraightPath(dx / flat, dz / flat, flat)) {
            return false;
        }
        this.getNavigation().stop();
        this.getMoveControl().setWantedPosition(x, y, z, speed);
        return true;
    }

    private boolean clearStraightPath(double dirX, double dirZ, double distance) {
        for (double step = 1.2D; step <= distance; step += 1.2D) {
            BlockPos feet = BlockPos.containing(
            this.getX() + dirX * step, this.getY(), this.getZ() + dirZ * step);
            if (HumanoidTraversal.isHazard(this.level(), feet)
            || HumanoidTraversal.isHazard(this.level(), feet.above())) {
                return false;
            }
            boolean ground = HumanoidTraversal.canStandOn(this.level(), feet);
            boolean blocked = !this.level().getBlockState(feet).getCollisionShape(this.level(), feet).isEmpty()
            && !this.level().getBlockState(feet.above()).getCollisionShape(this.level(), feet.above()).isEmpty();
            if (blocked || (!ground && HumanoidTraversal.platformDrop(this.level(), feet) > 1)) {
                return false;
            }
        }
        return true;
    }

    public boolean requestMove(double x, double y, double z, double speed, int priority) {
        if (priority < this.movePriority) {
            return false;
        }
        if (this.moveCooldown > 0 && priority <= this.movePriority) {
            return false;
        }
        if (this.stillHeadingTo(x, y, z)) {
            return true;
        }
        this.lastMoveX = x;
        this.lastMoveY = y;
        this.lastMoveZ = z;
        this.movePriority = priority;
        this.moveCooldown = MOVE_INTERVAL;
        this.moveState = this.resolveMoveState(x, y, z);
        switch (this.moveState) {
            case VEHICLE -> {
                this.getNavigation().stop();
                return true;
            }
            case CLIMB, PATH -> {
                if (!this.consumePathRequest(x, y, z)) {
                    return true;
                }
                if (!HumanoidPathBudget.tryConsume()) {
                    return false;
                }
                if (this.getNavigation().moveTo(x, y, z, speed)) {
                    this.pathFailures = 0;
                    return true;
                }
                this.onPathFailed();
                return false;
            }
            case DIRECT -> {
                if (this.walkDirect(x, y, z, speed)) {
                    return true;
                }
                this.moveState = MoveState.PATH;
                if (!HumanoidPathBudget.tryConsume()) {
                    return false;
                }
                return this.getNavigation().moveTo(x, y, z, speed);
            }
            default -> {
                return false;
            }
        }
    }

    private void onPathFailed() {
        this.pathFailures = Math.min(5, this.pathFailures + 1);
        this.pathFailUntil = this.tickCount + 20 * this.pathFailures;
    }

    private boolean consumePathRequest(double x, double y, double z) {
        if (this.tickCount < this.pathFailUntil) {
            return false;
        }
        int age = this.tickCount - this.pathRequestTick;
        if (age >= 0 && age < PATH_TTL_TICKS) {
            double dx = x - this.pathRequestX;
            double dy = y - this.pathRequestY;
            double dz = z - this.pathRequestZ;
            if (dx * dx + dy * dy + dz * dz < PATH_TARGET_SLACK * PATH_TARGET_SLACK
                    && !this.getNavigation().isDone()) {
                return false;
            }
        }
        this.pathRequestTick = this.tickCount;
        this.pathRequestX = x;
        this.pathRequestY = y;
        this.pathRequestZ = z;
        return true;
    }

    public MoveState moveState() {
        return this.moveState;
    }

    private MoveState resolveMoveState(double x, double y, double z) {
        if (this.isPassenger() || this.isVehicleCombat()) {
            return MoveState.VEHICLE;
        }
        if (this.onClimbable()
                || HumanoidTraversal.isClimbable(this.level(), this.blockPosition())
                || HumanoidTraversal.isClimbable(this.level(), this.blockPosition().above())) {
            return MoveState.CLIMB;
        }
        if (Math.abs(y - this.getY()) > 1.2D) {
            return MoveState.PATH;
        }
        if (!this.onGround() || this.isDowned()) {
            return MoveState.IDLE;
        }
        double dx = x - this.getX();
        double dz = z - this.getZ();
        if (dx * dx + dz * dz > 9.0D) {
            return MoveState.PATH;
        }
        return MoveState.DIRECT;
    }

    public boolean requestMove(Entity target, double speed, int priority) {
        if (this.stillHeadingTo(target.getX(), target.getY(), target.getZ())) {
            return true;
        }
        if (priority < this.movePriority) {
            return false;
        }
        if (this.moveCooldown > 0 && priority <= this.movePriority) {
            return false;
        }
        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);
        double aimX = target.getX();
        double aimZ = target.getZ();
        if (flat > 48.0D) {
            BlockPos waypoint = NavLod.waypoint(this, target.getX(), target.getZ());
            if (waypoint != null) {
                aimX = waypoint.getX() + 0.5D;
                aimZ = waypoint.getZ() + 0.5D;
            } else if (flat > DIRECT_RANGE - 1.0D) {
                double scale = (DIRECT_RANGE - 1.0D) / flat;
                aimX = this.getX() + dx * scale;
                aimZ = this.getZ() + dz * scale;
            }
        } else if (flat > DIRECT_RANGE - 1.0D) {
            double scale = (DIRECT_RANGE - 1.0D) / flat;
            aimX = this.getX() + dx * scale;
            aimZ = this.getZ() + dz * scale;
        }
        this.lastMoveX = aimX;
        this.lastMoveY = target.getY();
        this.lastMoveZ = aimZ;
        this.movePriority = priority;
        this.moveCooldown = MOVE_INTERVAL;
        if (this.onGround() && target instanceof LivingEntity living && this.gapToward(living)) {
            this.moveState = MoveState.LEAP;
            return true;
        }
        this.moveState = this.resolveMoveState(aimX, target.getY(), aimZ);
        switch (this.moveState) {
            case VEHICLE -> {
                this.getNavigation().stop();
                return true;
            }
            case CLIMB, PATH -> {
                if (!this.consumePathRequest(target.getX(), target.getY(), target.getZ())) {
                    return true;
                }
                if (!HumanoidPathBudget.tryConsume()) {
                    return false;
                }
                if (this.getNavigation().moveTo(aimX, target.getY(), aimZ, speed)) {
                    this.pathFailures = 0;
                    return true;
                }
                this.onPathFailed();
                return false;
            }
            case DIRECT -> {
                if (this.walkDirect(aimX, target.getY(), aimZ, speed)) {
                    return true;
                }
                this.moveState = MoveState.PATH;
                if (!this.consumePathRequest(aimX, target.getY(), aimZ)
                        || !HumanoidPathBudget.tryConsume()) {
                    if (this.horizontalCollision && this.onGround()) {
                        this.getJumpControl().jump();
                    }
                    return false;
                }
                if (this.getNavigation().moveTo(aimX, target.getY(), aimZ, speed)) {
                    this.pathFailures = 0;
                    return true;
                }
                this.onPathFailed();
                return false;
            }
            default -> {
                return true;
            }
        }
    }

    private void tickPlatformState() {
        if (this.level().isClientSide || this.tickCount % 20 != 0) {
            return;
        }
        this.platformY = HumanoidTraversal.nearHighEdge(this.level(), this.blockPosition())
        ? this.blockPosition().getY()
        : Integer.MIN_VALUE;
    }

    private void tickCrawl() {
        if (this.level().isClientSide || this.isDowned()) {
            return;
        }
        if (this.onHighPlatform()
        && HumanoidTraversal.platformDrop(this.level(), this.blockPosition()) > 1) {
            this.crawling = false;
            this.setPose(Pose.STANDING);
            return;
        }
        BlockPos here = this.blockPosition();
        boolean headHere = HumanoidTraversal.headBlocked(this.level(), here);
        float yaw = (float) Math.toRadians(this.getYRot());
        double dirX = -Math.sin(yaw);
        double dirZ = Math.cos(yaw);
        boolean headAhead = HumanoidTraversal.headBlocked(this.level(), BlockPos.containing(
        this.getX() + dirX, this.getY(), this.getZ() + dirZ));
        boolean needCrawl = headHere || headAhead;
        if (needCrawl && !this.crawling) {
            this.crawling = true;
            this.setPose(Pose.SWIMMING);
            return;
        }
        if (this.crawling && !needCrawl) {
            this.crawling = false;
            this.setPose(Pose.STANDING);
            return;
        }
        if (this.crawling && this.onGround()
        && HumanoidTraversal.stepUpAhead(this.level(), here, dirX, dirZ)) {
            this.getJumpControl().jump();
        }
    }

    private void tickLeapFlag() {
        if (!this.level().isClientSide && this.entityData.get(DATA_LEAP) && this.onGround()) {
            this.entityData.set(DATA_LEAP, false);
            this.jumpTarget = null;
        }
    }

    private void tickLeapSteer() {
        if (!this.entityData.get(DATA_LEAP) || this.onGround()) {
            this.jumpTarget = null;
            return;
        }
        this.jumpSpeed *= 0.91D;
        double dx = this.jumpDirX;
        double dz = this.jumpDirZ;
        BlockPos target = this.jumpTarget;
        if (target != null) {
            double tx = target.getX() + 0.5D - this.getX();
            double tz = target.getZ() + 0.5D - this.getZ();
            double length = Math.sqrt(tx * tx + tz * tz);
            if (length > 0.35D) {
                dx = tx / length;
                dz = tz / length;
            }
        }
        this.setDeltaMovement(dx * this.jumpSpeed, this.getDeltaMovement().y, dz * this.jumpSpeed);
    }

    private boolean stepUpAhead(double dirX, double dirZ) {
        BlockPos ahead = BlockPos.containing(
        this.getX() + dirX, this.getY(), this.getZ() + dirZ);
        BlockPos feet = ahead;
        BlockPos head = ahead.above();
        boolean feetSolid = !this.level().getBlockState(feet).getCollisionShape(this.level(), feet).isEmpty();
        boolean headFree = this.level().getBlockState(head).getCollisionShape(this.level(), head).isEmpty();
        return feetSolid && headFree;
    }

    private void tickLaneCentering() {
        if (this.level().isClientSide || this.isDowned() || this.isPassenger()) {
            return;
        }
        if (this.tickCount % 3 != 0) {
            return;
        }
        Vec3 delta = this.getDeltaMovement();
        double speed = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        if (speed < 0.06D) {
            return;
        }
        double offset = HumanoidTraversal.corridorOffset(this.level(), this.blockPosition(),
        delta.x, delta.z, 4);
        if (Math.abs(offset) < 0.5D) {
            return;
        }
        offset = Mth.clamp(offset, -2.0D, 2.0D);
        double dirX = delta.x / speed;
        double dirZ = delta.z / speed;
        double push = offset * 0.02D;
        this.setDeltaMovement(delta.x - dirZ * push, delta.y, delta.z + dirX * push);
    }

    private boolean reachesLanding(double forward, double required) {
        double vx = forward;
        double vy = JUMP_UP;
        double travelled = 0.0D;
        for (int tick = 0; tick < 40; tick++) {
            travelled += vx;
            vy -= 0.08D;
            vx *= 0.91D;
            vy *= 0.98D;
            if (vy < 0.0D && travelled >= required) {
                return true;
            }
            if (vy < -0.5D) {
                break;
            }
        }
        return false;
    }

    private double solveForward(double required) {
        for (double candidate = MIN_JUMP_FORWARD; candidate <= MAX_JUMP_FORWARD + 1.0E-4D; candidate += 0.02D) {
            if (this.reachesLanding(candidate, required)) {
                return candidate;
            }
        }
        return 0.0D;
    }

    private void chooseAnotherRoute() {
        this.parkourBlocked = 40;
        if (!this.getNavigation().isDone()) {
            return;
        }
        LivingEntity target = this.getTarget();
        if (target != null) {
            this.requestMove(target, 1.1D, 2);
            return;
        }
        Player player = this.level().getNearestPlayer(this, ENGAGE_RADIUS);
        if (player != null) {
            this.requestMove(player, 1.1D, 1);
        }
    }

    private void tickClimb() {
        if (this.level().isClientSide || this.isDowned()) {
            return;
        }
        boolean onLadder = HumanoidTraversal.isClimbable(this.level(), this.blockPosition())
        || HumanoidTraversal.isClimbable(this.level(), this.blockPosition().below());
        if (!onLadder) {
            if (this.jumpToLadder()) {
                return;
            }
            return;
        }
        Path path = this.getNavigation().getPath();
        if (path == null || path.isDone()) {
            return;
        }
        int index = path.getNextNodeIndex();
        if (index < 0 || index >= path.getNodeCount()) {
            return;
        }
        Node node = path.getNode(index);
        if (node == null) {
            return;
        }
        double dy = node.y - this.getY();
        if (dy > 0.4D) {
            this.setDeltaMovement(this.getDeltaMovement().x, 0.2D, this.getDeltaMovement().z);
            this.hasImpulse = true;
        } else if (dy < -0.6D) {
            this.setDeltaMovement(this.getDeltaMovement().x, -0.2D, this.getDeltaMovement().z);
            this.hasImpulse = true;
        }
    }

    private boolean jumpToLadder() {
        if (!this.onGround() || this.leapCooldown > 0) {
            return false;
        }
        double yaw = Math.toRadians(this.getYRot());
        double dirX = -Math.sin(yaw);
        double dirZ = Math.cos(yaw);
        for (double step = 0.6D; step <= 1.6D; step += 0.5D) {
            BlockPos probe = BlockPos.containing(
            this.getX() + dirX * step, this.getY(), this.getZ() + dirZ * step);
            if (!HumanoidTraversal.isClimbable(this.level(), probe.above())) {
                continue;
            }
            if (!HumanoidTraversal.canStandOn(this.level(), this.blockPosition())) {
                return false;
            }
            this.setDeltaMovement(this.getDeltaMovement().x + dirX * 0.12D, 0.42D,
            this.getDeltaMovement().z + dirZ * 0.12D);
            this.hasImpulse = true;
            this.leapCooldown = LEAP_COOLDOWN_TICKS;
            return true;
        }
        return false;
    }

    private void tickParkour() {
        if (this.leapCooldown > 0) {
            this.leapCooldown--;
        }
        if (this.level().isClientSide || this.isDowned()) {
            return;
        }
        if (this.parkourBlocked > 0) {
            this.parkourBlocked--;
            return;
        }
        if (!this.onGround() || this.leapCooldown > 0) {
            return;
        }
        LivingEntity chase = this.getTarget();
        if (chase != null && chase.getY() < this.getY() - 5.0D) {
            return;
        }
        this.parkourReason = "search";
        double[] dir = this.jumpDirection();
        if (dir == null) {
            return;
        }
        double dx = dir[0];
        double dz = dir[1];
        double yaw = Math.toRadians(this.getYRot());
        if (dx * -Math.sin(yaw) + dz * Math.cos(yaw) < 0.7D) {
            this.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
            this.yBodyRot = this.getYRot();
            this.setYHeadRot(this.getYRot());
            return;
        }
        HumanoidTraversal.JumpPlan plan = HumanoidTraversal.planJump(this.level(),
        this.blockPosition(), dx, dz, 7);
        if (plan == null) {
            this.parkourReason = "no-landing";
            return;
        }
        BlockPos landing = plan.landing();
        double dy = landing.getY() - this.getY();
        if (dy < -0.6D) {
            this.parkourReason = "drop";
            return;
        }
        if (dy > 1.2D) {
            return;
        }
        if (this.onHighPlatform() && Math.abs(landing.getY() - this.platformY) > 1) {
            return;
        }
        BlockPos goalPos = chase != null
        ? chase.blockPosition()
        : BlockPos.containing(this.getX() + dx * 8.0D, this.getY(),
        this.getZ() + dz * 8.0D);
        if (landing.distSqr(goalPos) > this.blockPosition().distSqr(goalPos) - 0.25D) {
            return;
        }
        this.parkourGap = plan.travel();
        double edgeGap = Math.max(0.0D, plan.gapWidth() - this.getBbWidth());
        if (edgeGap < 0.35D) {
            this.parkourReason = "too-small";
            return;
        }
        if (edgeGap > MAX_JUMP_REACH) {
            this.parkourReason = "too-wide";
            this.chooseAnotherRoute();
            return;
        }
        double forward = this.solveForward(plan.travel() + 0.1D);
        if (forward <= 0.0D) {
            this.parkourReason = "short";
            this.chooseAnotherRoute();
            return;
        }
        this.setSprinting(forward > 0.5D);
        this.entityData.set(DATA_LEAP, true);
        this.jumpDirX = dx;
        this.jumpDirZ = dz;
        this.jumpSpeed = forward;
        this.jumpTarget = landing;
        this.suppressReactions(LEAP_REACTION_GRACE);
        this.setDeltaMovement(dx * forward, JUMP_UP, dz * forward);
        this.hasImpulse = true;
        this.leapCooldown = LEAP_RETRY_COOLDOWN_TICKS;
        this.parkourReason = "jumped";
        this.moveState = MoveState.LEAP;
    }

    private double[] jumpDirection() {
        List<double[]> candidates = new ArrayList<>(2);
        BlockPos next = this.intendedStep();
        if (next != null) {
            double dx = next.getX() + 0.5D - this.getX();
            double dz = next.getZ() + 0.5D - this.getZ();
            double length = Math.sqrt(dx * dx + dz * dz);
            if (length > 0.6D) {
                candidates.add(new double[]{dx / length, dz / length});
            }
        }
        Vec3 intent = this.intendedDirection();
        if (intent != null) {
            boolean duplicate = false;
            for (double[] candidate : candidates) {
                if (candidate[0] * intent.x + candidate[1] * intent.z > 0.98D) {
                    duplicate = true;
                    break;
                }
            }
            if (!duplicate) {
                candidates.add(new double[]{intent.x, intent.z});
            }
        }
        for (double[] candidate : candidates) {
            if (HumanoidTraversal.planJump(this.level(), this.blockPosition(),
            candidate[0], candidate[1], 7) != null) {
                return candidate;
            }
        }
        return candidates.isEmpty() ? null : candidates.get(0);
    }

    private void tickStuckRecovery() {
        if (this.level().isClientSide) {
            return;
        }
        Player player = this.level().getNearestPlayer(this, ASSIST_RADIUS);
        if (player == null || this.distanceToSqr(player) > 48.0D * 48.0D) {
            this.stuckBelowTicks = 0;
            return;
        }
        boolean cannotPath = this.getNavigation().isDone();
        boolean walled = HumanoidTraversal.isTrapped(this.level(), this.blockPosition());
        boolean unreachable = cannotPath && walled;
        if (player.getY() - this.getY() < 5.0D && !unreachable) {
            this.stuckBelowTicks = 0;
            return;
        }
        if (++this.stuckBelowTicks < STUCK_TELEPORT_TICKS) {
            return;
        }
        this.stuckBelowTicks = 0;
        BlockPos landing = HumanoidTraversal.findLandingSpot(this.level(),
        player.blockPosition(), 5);
        BlockPos spot = landing != null ? landing : player.blockPosition();
        this.getNavigation().stop();
        this.suppressReactions(80);
        this.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, this.getYRot(), this.getXRot());
        this.setDeltaMovement(Vec3.ZERO);
        this.hasImpulse = false;
    }

    private void tickReturnToPlayer() {
        if (this.level().isClientSide) {
            return;
        }
        Player player = this.ownerPlayer();
        if (player == null || player.level() != this.level()
                || this.distanceToSqr(player) < LEASH_DISTANCE * LEASH_DISTANCE) {
            this.farFromPlayerTicks = 0;
            return;
        }
        if (++this.farFromPlayerTicks < LEASH_TICKS) {
            return;
        }
        this.farFromPlayerTicks = 0;
        BlockPos landing = HumanoidTraversal.findLandingSpot(this.level(),
        player.blockPosition(), 4);
        BlockPos spot = landing != null ? landing : player.blockPosition();
        this.getNavigation().stop();
        this.suppressReactions(80);
        this.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, this.getYRot(), this.getXRot());
        this.setDeltaMovement(Vec3.ZERO);
        this.hasImpulse = false;
    }

    public boolean isVehicleCombat() {
        return this.vehicleCombat;
    }

    public void setVehicleCombat(boolean value) {
        this.vehicleCombat = value;
    }

    public boolean isDrivingVehicle() {
        return this.drivingVehicle;
    }

    public void setDrivingVehicle(boolean driving) {
        this.drivingVehicle = driving;
    }

    public long vehicleShotMillis() {
        return this.vehicleShotMillis;
    }

    public void markVehicleShot(long millis) {
        this.vehicleShotMillis = millis;
    }

    public void knockDownServer(int ticks) {
        if (!this.level().isClientSide) {
            this.knockDown(ticks);
        }
    }

    public boolean isDowned() {
        return this.downedTicks > 0;
    }

    public void knockDown(int ticks) {
        if (this.level().isClientSide || this.isDowned()) {
            return;
        }
        if (this.tickCount < this.downedCooldownUntil) {
            return;
        }
        this.downedCooldownUntil = this.tickCount + ticks + DOWNED_COOLDOWN;
        this.downedTicks = Math.max(this.downedTicks, ticks);
        this.entityData.set(DATA_DOWNED, true);
        this.clearAggro();
        this.getNavigation().stop();
        this.setDeltaMovement(this.getDeltaMovement().x * 0.4D, 0.18D, this.getDeltaMovement().z * 0.4D);
        this.hasImpulse = true;
    }

    private void clearAggro() {
        for (Mob mob : this.level().getEntitiesOfClass(
        Mob.class, this.getBoundingBox().inflate(ENGAGE_RADIUS))) {
            if (mob.getTarget() == this) {
                mob.setTarget(null);
            }
        }
    }

    private void tickDowned() {
        if (this.downedTicks <= 0) {
            return;
        }
        this.downedTicks--;
        this.getNavigation().stop();
        if (this.downedTicks % 10 == 0) {
            this.clearAggro();
        }
        if (this.downedTicks == 0) {
            this.entityData.set(DATA_DOWNED, false);
            this.setPose(Pose.STANDING);
            this.setDeltaMovement(Vec3.ZERO);
            this.hasImpulse = false;
        }
    }

    public void setConvertedHit(boolean converted) {
        this.convertedHit = converted;
    }

    public boolean isApplyingHit() {
        return this.applyingHit;
    }

    public void dieFromDirectHealthWrite(DamageSource source) {
        if (this.level().isClientSide || this.isDeadOrDying()) {
            return;
        }
        if (!this.bypassProtections && this.tickCount >= this.lastStandReadyAt) {
            this.lastStandUntil = this.tickCount + LAST_STAND_GRACE;
            this.lastStandReadyAt = this.tickCount + LAST_STAND_COOLDOWN;
            this.setHealth(1.0F);
            return;
        }
        this.bypassProtections = true;
        try {
            this.setHealth(0.0F);
        } finally {
            this.bypassProtections = false;
        }
        this.die(source);
    }

    public void rememberAttacker(LivingEntity attacker) {
        if (attacker == null || attacker == this) {
            return;
        }
        this.lastAttacker = attacker;
        this.lastAttackerAt = this.tickCount;
    }

    public LivingEntity recentAttacker() {
        if (this.lastAttacker == null || this.lastAttacker.isRemoved()
        || this.tickCount - this.lastAttackerAt > ATTACKER_MEMORY_TICKS) {
            return null;
        }
        return this.lastAttacker;
    }

    public boolean bypassesProtections() {
        return this.bypassProtections;
    }

    public boolean removeForStorage() {
        boolean previous = this.bypassProtections;
        this.bypassProtections = true;
        try {
            this.discard();
            return this.isRemoved();
        } finally {
            this.bypassProtections = previous;
        }
    }

    private static boolean isCreativeSource(DamageSource source) {
        return source.getEntity() instanceof Player player && player.isCreative()
        || source.getDirectEntity() instanceof Player shooter && shooter.isCreative();
    }

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }

    private static boolean isFriendlyCreature(LivingEntity entity) {
        if (entity instanceof OwnableEntity own && own.getOwnerUUID() != null) {
            return true;
        }
        return !(entity instanceof Enemy);
    }

    public static boolean isFriendlySource(DamageSource source) {
        String id = source.getMsgId();
        if (id != null && (id.contains("slashblade") || id.contains("slash_blade"))) {
            return true;
        }
        Entity attacker = source.getEntity();
        Entity direct = source.getDirectEntity();
        if (direct instanceof BoomEntity bomb) {
            Entity bombOwner = bomb.owner();
            if (bombOwner instanceof NeutralHumanoid) {
                return true;
            }
            if (bombOwner instanceof Player player) {
                return !player.isCreative();
            }
        }
        if (direct instanceof Projectile projectile) {
            Entity projectileOwner = projectile.getOwner();
            if (projectileOwner instanceof NeutralHumanoid) {
                return true;
            }
            if (projectileOwner instanceof Player player) {
                return !player.isCreative();
            }
        }
        if (attacker instanceof NeutralHumanoid || direct instanceof NeutralHumanoid) {
            return true;
        }
        if (attacker instanceof Player player) {
            return !player.isCreative();
        }
        return direct instanceof Player player && !player.isCreative();
    }

    private boolean blocksWithShield(DamageSource source) {
        if (!this.hasShield() || this.shieldBreakTicks > 0) {
            return false;
        }

        return !source.is(DamageTypes.FELL_OUT_OF_WORLD)
        && !source.is(DamageTypes.MAGIC)
        && !source.is(DamageTypes.GENERIC_KILL);
    }

    private void breakShield() {
        this.shieldBreakTicks = SHIELD_BREAK_TICKS;
        this.shieldBreaks++;
        if (this.shieldBreaks < SHIELD_BREAK_LIMIT) {
            return;
        }
        this.shield = ItemStack.EMPTY;
        this.shieldBreaks = 0;
        this.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }

    private static final int SHIELD_BREAK_TICKS = 100;

    private static final int SHIELD_BREAK_LIMIT = 3;

    public boolean bladeSkillReady() {
        return this.bladeSkillCooldown <= 0;
    }

    public void onBladeSkillUsed() {
        this.bladeSkillCooldown = BLADE_SKILL_INTERVAL;
        this.bladeSkillUses++;
    }

    public boolean wantsSuperArt() {
        return this.bladeSkillUses % 3 == 2;
    }

    public void chooseGunFor(double distance) {
        if (this.stance != Stance.RANGED) {
            return;
        }

        double threshold = this.usingLongGun ? LONG_RANGE_SWITCH - LONG_RANGE_HYSTERESIS : LONG_RANGE_SWITCH;
        boolean indoorBlock = this.isIndoors()
        && "rpg".equalsIgnoreCase(TaczRifles.gunType(this.longRangedWeapon));
        boolean wantLong = distance > threshold && !this.longRangedWeapon.isEmpty() && !indoorBlock;
        ItemStack wanted = wantLong ? this.longRangedWeapon : this.rangedWeapon;
        if (wanted.isEmpty()) {
            return;
        }

        if (wantLong == this.usingLongGun) {
            return;
        }
        this.usingLongGun = wantLong;
        this.setItemSlot(EquipmentSlot.MAINHAND, wanted.copy());
        }

    private static final double LONG_RANGE_SWITCH = 64.0D;

    @Nullable
    public BlockPos getDestination() {
        return this.destination;
    }

    public void setDestination(@Nullable BlockPos destination) {
        this.destination = destination;
    }

    public BlockPos getHome() {
        if (this.home == null) {
            this.home = this.blockPosition();
        }
        return this.home;
    }

    public void setHome(BlockPos home) {
        this.home = home.immutable();
    }

    public boolean isFollowEnabled() {
        return this.followEnabled;
    }

    public void setFollowEnabled(boolean enabled) {
        this.followEnabled = enabled;
    }

    @Override
    public void die(DamageSource source) {
        if (this.getHealth() > 0.0F && !this.bypassProtections) {
            return;
        }
        DamageLock.release(this.getUUID());
        super.die(source);
        if (this.level().isClientSide) {
            return;
        }

        for (LivingEntity nearby : this.level().getEntitiesOfClass(LivingEntity.class,
        this.getBoundingBox().inflate(DEATH_BLAST_RADIUS),
        candidate -> candidate != this && candidate.isAlive()
        && !(candidate instanceof Player)
        && !(candidate instanceof NeutralHumanoid))) {
            nearby.invulnerableTime = 0;
            nearby.hurt(this.damageSources().magic(), nearby.getMaxHealth() * DEATH_BLAST_FRACTION);
            if (!(nearby instanceof Player) && !isFriendlyCreature(nearby)) {
                DamageLock.lockFraction(nearby, this.level().getGameTime(),
                DEATH_BLAST_FRACTION, DEATH_BLAST_LOCK_TICKS, this.getUUID());
            }
        }

        for (Player nearby : this.level().getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(NEAREST_PLAYER_RADIUS))) {
            double distance = nearby.distanceTo(this);
            int amplifier = distance < 8.0D ? 2 : distance < 16.0D ? 1 : 0;
            nearby.addEffect(new MobEffectInstance(
            ModEffects.SHAKE.get(), 30, amplifier, false, false, false));
        }
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
            this.getX(), this.getY() + 0.8D, this.getZ(), 3, 1.2D, 0.8D, 1.2D, 0.0D);
            server.sendParticles(ParticleTypes.LARGE_SMOKE,
            this.getX(), this.getY() + 0.6D, this.getZ(), 60, 2.2D, 1.4D, 2.2D, 0.03D);
            server.sendParticles(ParticleTypes.EXPLOSION,
            this.getX(), this.getY() + 0.6D, this.getZ(), 12, 2.0D, 1.0D, 2.0D, 0.0D);
        }
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
        SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 4.0F, 0.8F);
        }

    private static final double DEATH_BLAST_RADIUS = 8.0D;

    private static final float DEATH_BLAST_FRACTION = 0.63F;

    private static final int DEATH_BLAST_LOCK_TICKS = 3600;

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ATTACK_SEQ, 0);
        this.entityData.define(DATA_ATTACK_TICKS, 0);
        this.entityData.define(DATA_DOWNED, false);
        this.entityData.define(DATA_LEAP, false);
        this.entityData.define(DATA_GRACE, 0);
    }

    public int markAttack() {
        int next = this.entityData.get(DATA_ATTACK_SEQ) + 1;
        this.entityData.set(DATA_ATTACK_SEQ, next);
        this.entityData.set(DATA_ATTACK_TICKS, ATTACK_ANIM_TICKS);
        return next;
    }

    public double attackFrame() {
        int ticks = this.entityData.get(DATA_ATTACK_TICKS);
        return ticks > 0 ? ATTACK_ANIM_TICKS - ticks : 0.0D;
    }

    public int attackSequence() {
        return this.entityData.get(DATA_ATTACK_SEQ);
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target instanceof Player
        || target instanceof NeutralHumanoid) {
            super.setTarget(null);
            return;
        }
        super.setTarget(target);
    }

    public boolean doHurtTarget(Entity target) {
        if (target instanceof Player
        || target instanceof NeutralHumanoid) {
            return false;
        }

        if (this.holdsBlade) {
        }
        double damage = this.getAttributeValue(Attributes.ATTACK_DAMAGE)
        + HumanoidWeapons.attackBonus(this.getMainHandItem());
        if (damage <= 0.0D) {
            return false;
        }

        boolean hit = target.hurt(this.damageSources().mobAttack(this), (float) damage);
        if (hit) {
            this.doEnchantDamageEffects(this, target);
            this.setLastHurtMob(target);
        }
        return hit;
    }

    @Override
    public void performRangedAttack(LivingEntity target, float distanceFactor) {
        TaczShooter.fire(this, target);
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    @Override
    public boolean addEffect(MobEffectInstance effect, @Nullable Entity source) {
        return false;
    }

    @Override
    public void forceAddEffect(MobEffectInstance effect, @Nullable Entity source) {
    }

    @Override
    public boolean canHoldItem(ItemStack stack) {
        WeaponKind kind = HumanoidWeapons.kindOf(stack);
        return kind == WeaponKind.NONE || this.profile.allows(kind);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack offered = player.getItemInHand(hand);

        if (!player.isShiftKeyDown()) {
            return super.mobInteract(player, hand);
        }
        if (offered.isEmpty()) {
            return super.mobInteract(player, hand);
        }
        boolean shield = HumanoidToggles.isEnabled(HumanoidToggles.Slot.SHIELD)
        && HumanoidWeapons.isShield(offered);
        WeaponKind kind = shield ? WeaponKind.NONE : HumanoidWeapons.kindOf(offered);
        boolean gun = kind == WeaponKind.GUN && this.profile.weapons().allowsGun()
        && HumanoidToggles.isEnabled(HumanoidToggles.Slot.RANGED);
        boolean melee = kind == WeaponKind.BLADE && this.profile.weapons().allowsBlade()
        && HumanoidToggles.isEnabled(HumanoidToggles.Slot.MELEE);
        if (!shield && !gun && !melee) {
            return super.mobInteract(player, hand);
        }
        if (!this.level().isClientSide) {
            if (shield) {
                this.installShield(offered);
            } else if (gun) {
                this.installRanged(offered);
            } else {
                this.installMelee(offered);
            }
            if (!player.isCreative()) {
                offered.shrink(1);
            }
            this.playSound(SoundEvents.ARMOR_EQUIP_GENERIC, 1.0F, 1.0F);
            this.setPersistenceRequired();
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    private void installShield(ItemStack offered) {
        this.shield = single(offered);
        ItemStack previous = this.getOffhandItem();
        this.setItemSlot(EquipmentSlot.OFFHAND, single(offered));
        if (!previous.isEmpty() && !previous.is(Items.SHIELD)) {
            this.spawnAtLocation(previous);
        }
    }

    private void installRanged(ItemStack offered) {
        ItemStack candidate = single(offered);
        TaczRifles.prepareForMob(candidate);
        String type = TaczRifles.gunType(candidate).toLowerCase(Locale.ROOT);
        boolean longRange = "sniper".equals(type) || "dmr".equals(type);

        ItemStack previous = longRange ? this.longRangedWeapon : this.rangedWeapon;
        if (longRange) {
            this.longRangedWeapon = candidate;
        } else {
            this.rangedWeapon = candidate;
        }
        if (!previous.isEmpty() && previous.getItem() != candidate.getItem()) {
            this.spawnAtLocation(previous);
        }
        this.stance = Stance.RANGED;
        ItemStack inHand = longRange ? this.longRangedWeapon : this.rangedWeapon;
        this.forceMainHand(inHand.copy());
    }

    private void installMelee(ItemStack offered) {
        ItemStack previous = this.meleeWeapon;
        this.meleeWeapon = single(offered);
        if (!previous.isEmpty() && !HumanoidWeapons.isBuiltinSword(previous)
        && previous.getItem() != this.meleeWeapon.getItem()) {
            this.spawnAtLocation(previous);
        }
        this.stance = Stance.MELEE;
        this.forceMainHand(this.meleeWeapon.copy());
        this.setItemSlot(EquipmentSlot.OFFHAND, HumanoidWeapons.builtinShield());
    }

    private static ItemStack single(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        return copy;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        ItemStack carried = this.stance == Stance.RANGED ? this.meleeWeapon : this.rangedWeapon;
        if (!carried.isEmpty() && !HumanoidWeapons.isBuiltinSword(carried)) {
            this.spawnAtLocation(carried.copy());
        }
        if (HumanoidWeapons.isBuiltinSword(this.getMainHandItem())) {
            this.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
        super.dropCustomDeathLoot(source, looting, recentlyHit);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        if (this.ownerUUID != null) {
            tag.putUUID("iramskr_owner", this.ownerUUID);
        }
        super.addAdditionalSaveData(tag);
        if (!this.rangedWeapon.isEmpty()) {
            tag.put(TAG_RANGED, this.rangedWeapon.save(new CompoundTag()));
        }
        if (!this.longRangedWeapon.isEmpty()) {
            tag.put(TAG_LONG_RANGED, this.longRangedWeapon.save(new CompoundTag()));
        }
        if (!this.meleeWeapon.isEmpty()) {
            tag.put(TAG_MELEE, this.meleeWeapon.save(new CompoundTag()));
        }
        tag.putString(TAG_STANCE, this.stance.name());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("iramskr_owner")) {
            this.ownerUUID = tag.getUUID("iramskr_owner");
        }
        super.readAdditionalSaveData(tag);
        this.rangedWeapon = tag.contains(TAG_RANGED)
        ? ItemStack.of(tag.getCompound(TAG_RANGED))
        : ItemStack.EMPTY;
        this.gunsIssued = tag.contains(TAG_RANGED);
        this.longRangedWeapon = tag.contains(TAG_LONG_RANGED)
        ? ItemStack.of(tag.getCompound(TAG_LONG_RANGED))
        : ItemStack.EMPTY;
        this.meleeWeapon = tag.contains(TAG_MELEE)
        ? ItemStack.of(tag.getCompound(TAG_MELEE))
        : ItemStack.EMPTY;
        if (tag.contains(TAG_STANCE)) {
            try {
                this.stance = Stance.valueOf(tag.getString(TAG_STANCE));
            } catch (IllegalArgumentException ignored) {
                this.stance = Stance.MELEE;
            }
        }
        this.applyStance();
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dimensions) {
        return pose == Pose.STANDING ? EYE_HEIGHT : super.getStandingEyeHeight(pose, dimensions);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 1.0F;
    }
}
