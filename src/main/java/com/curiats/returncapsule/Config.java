package com.curiats.returncapsule;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

public final class Config {

    // Fixed values: no longer exposed in the config file; the defaults are kept in code.
    public static final com.curiats.returncapsule.util.FixedValue<Integer> SHOCK_STUN_TICKS = new com.curiats.returncapsule.util.FixedValue<>(60);
    public static final com.curiats.returncapsule.util.FixedValue<Double> SHOCK_DAMAGE = new com.curiats.returncapsule.util.FixedValue<>(200.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> SHOCK_TICK_DAMAGE = new com.curiats.returncapsule.util.FixedValue<>(1.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> SHOCK_OCCLUDED_MULTIPLIER = new com.curiats.returncapsule.util.FixedValue<>(0.25D);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> SHOCK_REFRESH_TICKS = new com.curiats.returncapsule.util.FixedValue<>(3);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> BOOM_SHOCK_TICKS = new com.curiats.returncapsule.util.FixedValue<>(160);
    public static final com.curiats.returncapsule.util.FixedValue<Boolean> BOOM_HURT_OWNER = new com.curiats.returncapsule.util.FixedValue<>(false);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> BOOM_SPAWN_HEIGHT = new com.curiats.returncapsule.util.FixedValue<>(600);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> SMASH_COLUMN_PASSES = new com.curiats.returncapsule.util.FixedValue<>(5);
    public static final com.curiats.returncapsule.util.FixedValue<Boolean> ADD_MOD_ITEMS = new com.curiats.returncapsule.util.FixedValue<>(true);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> VANILLA_LOOT_STACKS = new com.curiats.returncapsule.util.FixedValue<>(20);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> TACZ_MIN_GUNS = new com.curiats.returncapsule.util.FixedValue<>(1);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> TACZ_MAX_GUNS = new com.curiats.returncapsule.util.FixedValue<>(3);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> TACZ_MIN_ATTACHMENTS = new com.curiats.returncapsule.util.FixedValue<>(3);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> TACZ_MAX_ATTACHMENTS = new com.curiats.returncapsule.util.FixedValue<>(5);
    public static final com.curiats.returncapsule.util.FixedValue<Double> TACZ_AMMO_MULTIPLIER = new com.curiats.returncapsule.util.FixedValue<>(1.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> KILL_MARKER_RANGE = new com.curiats.returncapsule.util.FixedValue<>(128);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> KILL_MARKER_CHARGE_TICKS = new com.curiats.returncapsule.util.FixedValue<>(20);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> KILL_MARKER_INTERVAL_TICKS = new com.curiats.returncapsule.util.FixedValue<>(10);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> KILL_MARKER_DIAMONDS = new com.curiats.returncapsule.util.FixedValue<>(9);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> KILL_MARKER_DIAMOND_BLOCKS = new com.curiats.returncapsule.util.FixedValue<>(1);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> KILL_MARKER_MIN_SIMULATION_CHUNKS = new com.curiats.returncapsule.util.FixedValue<>(8);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> KILL_MARKER_MAX_QUEUED = new com.curiats.returncapsule.util.FixedValue<>(50);
    public static final com.curiats.returncapsule.util.FixedValue<Boolean> VEHICLE_AMMO_FREEZE = new com.curiats.returncapsule.util.FixedValue<>(true);
    public static final com.curiats.returncapsule.util.FixedValue<Boolean> VEHICLE_AMMO_KEEP_HOMING = new com.curiats.returncapsule.util.FixedValue<>(true);
    public static final com.curiats.returncapsule.util.FixedValue<Boolean> VEHICLE_AMMO_KEEP_LONG_RANGE = new com.curiats.returncapsule.util.FixedValue<>(true);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> VEHICLE_AMMO_LONG_RANGE_BLOCKS = new com.curiats.returncapsule.util.FixedValue<>(160);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> VEHICLE_AMMO_TTL_TICKS = new com.curiats.returncapsule.util.FixedValue<>(12000);
    public static final com.curiats.returncapsule.util.FixedValue<Boolean> EQUIPMENT_SET_ENABLED = new com.curiats.returncapsule.util.FixedValue<>(true);
    public static final com.curiats.returncapsule.util.FixedValue<Double> EQUIPMENT_HIT_CAP_FRACTION = new com.curiats.returncapsule.util.FixedValue<>(0.20D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> EQUIPMENT_LOW_DAMAGE_IMMUNITY = new com.curiats.returncapsule.util.FixedValue<>(1.5D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> EQUIPMENT_DAMAGE_REDUCTION = new com.curiats.returncapsule.util.FixedValue<>(0.25D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> EQUIPMENT_SECOND_CAP_FRACTION = new com.curiats.returncapsule.util.FixedValue<>(0.30D);
    public static final com.curiats.returncapsule.util.FixedValue<Boolean> EQUIPMENT_EFFECT_IMMUNITY = new com.curiats.returncapsule.util.FixedValue<>(true);
    public static final com.curiats.returncapsule.util.FixedValue<Boolean> EQUIPMENT_REGEN_ENABLED = new com.curiats.returncapsule.util.FixedValue<>(true);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> EQUIPMENT_REGEN_AMPLIFIER = new com.curiats.returncapsule.util.FixedValue<>(1);
    public static final com.curiats.returncapsule.util.FixedValue<Boolean> EQUIPMENT_BLADE_ENABLED = new com.curiats.returncapsule.util.FixedValue<>(true);
    public static final com.curiats.returncapsule.util.FixedValue<Double> EQUIPMENT_BLADE_PERCENT = new com.curiats.returncapsule.util.FixedValue<>(5.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> EQUIPMENT_BLADE_MAX_HEALTH_CAP = new com.curiats.returncapsule.util.FixedValue<>(20.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> EQUIPMENT_SUPPORT_HEAL_PERCENT = new com.curiats.returncapsule.util.FixedValue<>(5.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> EQUIPMENT_ARMOR_TOUGHNESS = new com.curiats.returncapsule.util.FixedValue<>(10.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> EQUIPMENT_BLADE_PLAYER_FLOOR = new com.curiats.returncapsule.util.FixedValue<>(1.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> EQUIPMENT_HEALTH_BONUS = new com.curiats.returncapsule.util.FixedValue<>(180.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> EQUIPMENT_HEALTH_REGEN = new com.curiats.returncapsule.util.FixedValue<>(3.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Boolean> EQUIPMENT_GUARD_ENABLED = new com.curiats.returncapsule.util.FixedValue<>(true);
    public static final com.curiats.returncapsule.util.FixedValue<Double> EQUIPMENT_GUARD_CHANCE = new com.curiats.returncapsule.util.FixedValue<>(0.30D);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> EQUIPMENT_GUARD_TICKS = new com.curiats.returncapsule.util.FixedValue<>(60);
    public static final com.curiats.returncapsule.util.FixedValue<Double> DAGGER_AURA_RADIUS = new com.curiats.returncapsule.util.FixedValue<>(5.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> DAGGER_AURA_DAMAGE = new com.curiats.returncapsule.util.FixedValue<>(3.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> DAGGER_TOXIN_CHANCE = new com.curiats.returncapsule.util.FixedValue<>(10);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> DAGGER_TOXIN_TICKS = new com.curiats.returncapsule.util.FixedValue<>(200);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> DAGGER_TOXIN_REGEN = new com.curiats.returncapsule.util.FixedValue<>(10);
    public static final com.curiats.returncapsule.util.FixedValue<Boolean> DAGGER_BOSS_TOXIN_IMMUNE = new com.curiats.returncapsule.util.FixedValue<>(true);
    public static final com.curiats.returncapsule.util.FixedValue<Double> HUMANOID_SEAL_SHARE = new com.curiats.returncapsule.util.FixedValue<>(0.03D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> HUMANOID_HIT_CAP_FRACTION = new com.curiats.returncapsule.util.FixedValue<>(0.20D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> HUMANOID_SECOND_CAP_FRACTION = new com.curiats.returncapsule.util.FixedValue<>(0.25D);
    public static final com.curiats.returncapsule.util.FixedValue<Boolean> ANCHOR_GUARD_ENABLED = new com.curiats.returncapsule.util.FixedValue<>(true);
    public static final com.curiats.returncapsule.util.FixedValue<Boolean> ANCHOR_GUARD_TELEPORT = new com.curiats.returncapsule.util.FixedValue<>(true);
    public static final com.curiats.returncapsule.util.FixedValue<Boolean> ANCHOR_GUARD_DEBUG = new com.curiats.returncapsule.util.FixedValue<>(false);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> ANCHOR_GUARD_LOGIN_GRACE = new com.curiats.returncapsule.util.FixedValue<>(100);
    public static final com.curiats.returncapsule.util.FixedValue<Boolean> ANCHOR_GUARD_REFLECT = new com.curiats.returncapsule.util.FixedValue<>(true);
    public static final com.curiats.returncapsule.util.FixedValue<String> ANCHOR_GUARD_MOD_MODE = new com.curiats.returncapsule.util.FixedValue<>("BLACKLIST");
    public static final com.curiats.returncapsule.util.FixedValue<List<String>> ANCHOR_GUARD_MODS = new com.curiats.returncapsule.util.FixedValue<>(List.of("srparasites"));

    public static final com.curiats.returncapsule.util.FixedValue<Integer> CAPSULE_OPEN_TICKS = new com.curiats.returncapsule.util.FixedValue<>(43);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> CAPSULE_CLOSE_TICKS = new com.curiats.returncapsule.util.FixedValue<>(20);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> LID_OPEN_TICKS = new com.curiats.returncapsule.util.FixedValue<>(15);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> LID_CLOSE_TICKS = new com.curiats.returncapsule.util.FixedValue<>(10);
    public static final com.curiats.returncapsule.util.FixedValue<Double> PARTICLE_SCALE = new com.curiats.returncapsule.util.FixedValue<>(1.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> TRAIL_SCALE = new com.curiats.returncapsule.util.FixedValue<>(1.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> SHAKE_AMPLITUDE = new com.curiats.returncapsule.util.FixedValue<>(6.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> SHAKE_SOUND_RANGE = new com.curiats.returncapsule.util.FixedValue<>(64.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> MODEL_YAW_OFFSET = new com.curiats.returncapsule.util.FixedValue<>(180.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> SMASH_SOUND_INTERVAL = new com.curiats.returncapsule.util.FixedValue<>(4);
    public static final com.curiats.returncapsule.util.FixedValue<Double> SMASH_SOUND_VOLUME = new com.curiats.returncapsule.util.FixedValue<>(1.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> SMASH_SOUND_PITCH = new com.curiats.returncapsule.util.FixedValue<>(0.8D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> IMPACT_SOUND_VOLUME = new com.curiats.returncapsule.util.FixedValue<>(5.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> IMPACT_SOUND_PITCH = new com.curiats.returncapsule.util.FixedValue<>(0.55D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> IMPACT_THUD_VOLUME = new com.curiats.returncapsule.util.FixedValue<>(4.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> IMPACT_THUD_PITCH = new com.curiats.returncapsule.util.FixedValue<>(0.55D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> LANDING_DROP_CHANCE = new com.curiats.returncapsule.util.FixedValue<>(0.4D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> LANDING_FIRE_CHANCE = new com.curiats.returncapsule.util.FixedValue<>(0.35D);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> LANDING_FIRE_RADIUS = new com.curiats.returncapsule.util.FixedValue<>(4);
    public static final com.curiats.returncapsule.util.FixedValue<Double> BOOM_FIRE_CHANCE = new com.curiats.returncapsule.util.FixedValue<>(0.4D);
    public static final com.curiats.returncapsule.util.FixedValue<Boolean> SCREEN_SHAKE = new com.curiats.returncapsule.util.FixedValue<>(true);
    public static final com.curiats.returncapsule.util.FixedValue<Double> SHAKE_RADIUS = new com.curiats.returncapsule.util.FixedValue<>(64.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> SHAKE_START_DISTANCE = new com.curiats.returncapsule.util.FixedValue<>(60.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> BOOM_RAYS = new com.curiats.returncapsule.util.FixedValue<>(30);
    public static final com.curiats.returncapsule.util.FixedValue<Double> BOOM_MIN_DAMAGE_MULTIPLIER = new com.curiats.returncapsule.util.FixedValue<>(0.1D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> BOOM_RADIUS_PER_POWER = new com.curiats.returncapsule.util.FixedValue<>(2.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> BOOM_INCIDENCE_DEGREES = new com.curiats.returncapsule.util.FixedValue<>(45.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Integer> BOOM_SPAWN_MARGIN_CHUNKS = new com.curiats.returncapsule.util.FixedValue<>(1);
    public static final com.curiats.returncapsule.util.FixedValue<Double> BOOM_MODEL_SCALE = new com.curiats.returncapsule.util.FixedValue<>(1.5D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> BOOM_MODEL_BASE_PITCH = new com.curiats.returncapsule.util.FixedValue<>(-90.0D);
    public static final com.curiats.returncapsule.util.FixedValue<Double> BOOM_FLARE_SCALE = new com.curiats.returncapsule.util.FixedValue<>(3.0D);

    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.IntValue SPAWN_HEIGHT;
    public static final ForgeConfigSpec.DoubleValue GRAVITY;
    public static final ForgeConfigSpec.DoubleValue TERMINAL_VELOCITY;
    public static final ForgeConfigSpec.BooleanValue MANNED_FALL_REALISTIC;
    public static final ForgeConfigSpec.IntValue MANNED_SPAWN_HEIGHT;
    public static final ForgeConfigSpec.DoubleValue MANNED_CRUISE_SPEED;
    public static final ForgeConfigSpec.DoubleValue MANNED_REALISTIC_SPEED;
    public static final ForgeConfigSpec.IntValue MANNED_HORIZONTAL_DISTANCE;
    public static final ForgeConfigSpec.IntValue MANNED_HORIZONTAL_START;

    public static final ForgeConfigSpec.BooleanValue BREAK_BLOCKS;

    public static final ForgeConfigSpec.BooleanValue HEALTH_GUARD;
    public static final ForgeConfigSpec.BooleanValue SHOCK_ENABLED;
    public static final ForgeConfigSpec.BooleanValue VEHICLE_AMMO_ENABLED;
    public static final ForgeConfigSpec.IntValue SMASH_INNER_RADIUS;
    public static final ForgeConfigSpec.IntValue SMASH_OUTER_RADIUS;
    public static final ForgeConfigSpec.DoubleValue SMASH_OUTER_CHANCE;

    public static final ForgeConfigSpec.DoubleValue IMPACT_HALF_SIZE;
    public static final ForgeConfigSpec.DoubleValue TRUE_DAMAGE;
    public static final ForgeConfigSpec.BooleanValue DAMAGE_OWNER;
    public static final ForgeConfigSpec.BooleanValue CLEAR_LANDING_AREA;
    public static final ForgeConfigSpec.BooleanValue CAPSULE_BREAK_BLOCKS;

    public static final ForgeConfigSpec.IntValue TRANSPORT_MAX_PASSENGERS;
    public static final ForgeConfigSpec.IntValue CONTAINER_SLOTS;
    public static final ForgeConfigSpec.IntValue DESIGNATOR_MAX_CHARGE;
    public static final ForgeConfigSpec.IntValue DESIGNATOR_CONFIRM_TICKS;
    public static final ForgeConfigSpec.IntValue DESIGNATOR_COOLDOWN_TICKS;
    public static final ForgeConfigSpec.IntValue PLATFORM_SEARCH_RADIUS;
    public static final ForgeConfigSpec.IntValue MARKER_GRACE_TICKS;
    public static final ForgeConfigSpec.IntValue MOD_ITEM_ROLLS;
    public static final ForgeConfigSpec.DoubleValue UNIQUE_WEAPON_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> MOD_LOOT_EXCLUDED_NAMESPACES;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> MOD_LOOT_EXCLUDED_ITEMS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> BLADE_NAMESPACES;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> ARCHIVABLE_WHITELIST;
    public static final ForgeConfigSpec.DoubleValue FILL_TARGET;

    public static final ForgeConfigSpec.DoubleValue BOOM_POWER;
    public static final ForgeConfigSpec.BooleanValue BOOM_DESTROY_TERRAIN;
    public static final ForgeConfigSpec.DoubleValue BOOM_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue BOOM_TRUE_DAMAGE;
    public static final ForgeConfigSpec.IntValue BOOM_MAX_LIFETIME_TICKS;
    public static final ForgeConfigSpec.BooleanValue BOOM_CHUNK_LOADING;
    public static final ForgeConfigSpec.IntValue PURSUIT_DRAIN_AFTER;
    public static final ForgeConfigSpec.IntValue PURSUIT_DRAIN_PER_TICK;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> ANCHOR_GUARD_WHITELIST;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> ANCHOR_GUARD_BOSSES;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> EQUIPMENT_BLOCKED_EFFECTS;
    public static final ForgeConfigSpec.BooleanValue ORDER_MARK_SOLID;
    public static final ForgeConfigSpec.DoubleValue ORDER_MARK_THICKNESS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("fall");
        MANNED_FALL_REALISTIC = builder
            .comment("拟真下坠：约 10 分钟；关闭则按 mannedCruiseSpeed 缩短(Realistic fall takes about ten minutes)",
                    "现实返回舱没有降落伞阶段的模拟，只是把下落速度放慢(Only the descent speed changes)")
            .define("mannedFallRealistic", false);
    MANNED_SPAWN_HEIGHT = builder
            .comment("载人返回舱起始高度，约 500km 近地轨道(Start height of the manned capsule, about 500 km)")
            .defineInRange("mannedSpawnHeight", 499697, 100, 8_000_000);
    MANNED_CRUISE_SPEED = builder
            .comment("拟真关闭时的巡航速度，约 3 分钟落地(Cruise speed when realistic fall is off, about three minutes)")
            .defineInRange("mannedCruiseSpeed", 160.0D, 8.0D, 2048.0D);
    MANNED_REALISTIC_SPEED = builder
            .comment("拟真开启时的巡航速度，约 10 分钟落地(Cruise speed when realistic fall is on, about ten minutes)")
            .defineInRange("mannedRealisticSpeed", 45.0D, 4.0D, 2048.0D);
    MANNED_HORIZONTAL_DISTANCE = builder
            .comment("拟真档的横向进场距离；0 表示纯垂直(Realistic lateral approach distance, 0 for a vertical fall)")
            .defineInRange("mannedHorizontalDistance", 2048, 0, 8192);
    MANNED_HORIZONTAL_START = builder
            .comment("开始横向移动的高度(Altitude where the lateral approach starts)")
            .defineInRange("mannedHorizontalStart", 10000, 100, 120000);
    SPAWN_HEIGHT = builder
                .comment("掉落高度 1740 格，落地约需 20 秒(Drop height 1740, about 20 seconds)" +
                        "a_air = 2s / t² = (2 × 1740) / 20² = 8.7 m/s², 但实际上是1470，我算错了")
                .defineInRange("spawnHeight", 1470, 20, 4000);
        GRAVITY = builder
                .comment("加速度(+speed)")
                .defineInRange("gravity", 0.08D, 0.0D, 1.0D);
        TERMINAL_VELOCITY = builder
                .comment("终端速度(Max=(+speed+0))")
                .defineInRange("terminalVelocity/终端速度", 3.92D, 0.1D, 20.0D);
        builder.pop();

        builder.push("behaviour");
        BREAK_BLOCKS = builder
                .comment("破坏方块(break Blocks)")
                .define("breakBlocks", true);
        HEALTH_GUARD = builder
                .comment("实体生命值为 0 或 NaN 时强制调用 die()(Force die() on a living entity whose health ended up zero or NaN; some modpacks leave such bodies standing)",
                        "只作为整合包兼容的兜底，默认开启(Only a compatibility fallback for packs; on by default)")
                .define("killInvalidHealth", true);
        SMASH_INNER_RADIUS = builder
                .comment("通道破坏范围(inner radius)")
                .defineInRange("innerRadius", 1, 0, 8);
        SMASH_OUTER_RADIUS = builder
                .comment("额外破坏范围(outer radius)")
                .defineInRange("额外破坏范围", 2, 0, 12);
        SMASH_OUTER_CHANCE = builder
                .comment("额外破坏范围内每 tick 的破坏概率(outer ring break chance per tick)")
                .defineInRange("最小破坏", 0.35D, 0.0D, 1.0D);
        builder.pop();

        builder.push("impact");
        IMPACT_HALF_SIZE = builder
                .comment("真伤边长，4.0 表示 8×8×8 的立方体(Half extent of the cubic true-damage area on every axis. 4.0 means an 8x8x8 cube)")
                .defineInRange("impactHalfSize", 4.0D, 0.5D, 64.0D);
        TRUE_DAMAGE = builder
                .comment("终结真伤(Finishing true damage dealt to every still standing living entity in the impact area)")
                .defineInRange("trueDamage", 5000.0D, 0.0D, 1_000_000.0D);
        DAMAGE_OWNER = builder
                .comment("使用召唤器的玩家是否也会受到伤害(Whether the player who used the caller is damaged too)")
                .define("damageOwner", true);
        CLEAR_LANDING_AREA = builder
                .comment("放置返回舱方块前，清空锚点上方空间(Clear a 3x3x2 space above the anchor before placing the capsule block)")
                .define("clearLandingArea", true);
        CAPSULE_BREAK_BLOCKS = builder
                .define("capsuleBreakBlocks", true);
        builder.pop();

        builder.push("shock");
        SHOCK_ENABLED = builder
                .comment("是否启用震荡效果(Whether shock effects are enabled)")
                .define("shockEnabled", true);
        builder.pop();

        builder.push("transport");
        TRANSPORT_MAX_PASSENGERS = builder
                .comment("运输舱内最多可乘坐的玩家数量(How many players can ride inside a transport capsule)")
                .defineInRange("maxPassengers", 3, 1, 8);
        CONTAINER_SLOTS = builder
                .comment("返回舱的存储槽位数，会向下取整为 9 的倍数，菜单会自动分页(Storage slots of a capsule. Rounded down to a multiple of 9; the menu pages automatically)")
                .defineInRange("containerSlots", 324, 9, 540);
        DESIGNATOR_MAX_CHARGE = builder
                .comment("运输指示器的最大充能(Maximum charge of the transport designator)",
                        "由于物品注册阶段配置值尚未加载，充能保存在物品 NBT 中(Charge is stored in item NBT because config values are not loaded yet during item registration)",
                        "仍携带旧耐久值的物品会在使用时自动迁移(items that still carry the old durability value migrate on use)")
                .defineInRange("designatorMaxCharge", 1000, 1, 100_000);
        DESIGNATOR_CONFIRM_TICKS = builder
                .comment("第二次使用指示器即可发射返回舱的时间窗口(Time window in which a second use of the designator launches the capsule)")
                .defineInRange("confirmWindowTicks", 200, 1, 2400);
        DESIGNATOR_COOLDOWN_TICKS = builder
                .comment("发射或登舱后施加的冷却时间(Cooldown applied after a capsule is launched or boarded)")
                .defineInRange("useCooldownTicks", 200, 0, 2400);
        PLATFORM_SEARCH_RADIUS = builder
                .comment("在被点击方块周围搜索黑曜石发射平台的半径(Radius searched around the clicked block for an obsidian launch platform)")
                .defineInRange("platformSearchRadius", 2, 0, 8);
        MARKER_GRACE_TICKS = builder
                .comment("指示器标记消失后，运输标记继续存在的时长(How long a marker survives after its designator token disappears)")
                .defineInRange("markerGraceTicks", 6000, 20, 240_000);
        builder.pop();

        builder.push("animation");
        builder.pop();

        builder.push("visual");
        ORDER_MARK_SOLID = builder
                .comment("调试用：以纯纹理代替能量流显示秩序烙印(Solid texture instead of the energy swirl)")
                .define("orderMarkSolid", false);
        ORDER_MARK_THICKNESS = builder
                .comment("秩序烙印外壳的膨胀厚度，单位为格(Shell thickness of the Order Mark overlay, in blocks)")
                .defineInRange("orderMarkThickness", 0.03D, 0.0D, 0.25D);
        builder.pop();

        builder.push("new_order");
        ARCHIVABLE_WHITELIST = builder
                .comment("额外允许归档的生物注册名白名单，支持 modid:* 通配",
                        "Extra entity ids allowed to be archived, accepts modid:* wildcards")
                .defineListAllowEmpty("archivableWhitelist", List.of(), entry -> entry instanceof String);
        builder.pop();

        builder.push("loot");
        MOD_ITEM_ROLLS = builder
                .comment("每次开舱从模组物品池抽取多少次，0 表示关闭(How many draws a capsule makes from the mod item pool; 0 disables it)",
                        "原版战利品表约有 33-44 次抽取，所以这个值太小的话舱里会几乎全是原版物品(The vanilla tables roll 33-44 times, so a small value here leaves the capsule almost entirely vanilla)")
                .defineInRange("modItemRolls", 32, 0, 256);
        UNIQUE_WEAPON_CHANCE = builder
                .comment("三阶舱携带一把无合成表独特武器的概率，每个舱最多一把(Chance that a tier III capsule carries one uncraftable unique weapon; at most one per capsule)",
                        "目前支持 T.E.B.L. Slashblades (tcpl)，装了才会生效(Currently supports T.E.B.L. Slashblades (tcpl); only active when that mod is installed)")
                .defineInRange("uniqueWeaponChance", 0.5D, 0.0D, 1.0D);
        BLADE_NAMESPACES = builder
                .comment("哪些模组命名空间的武器算作拔刀剑，按攻击伤害分阶级(Bleeding-edge: namespaces whose weapons count as slashblades, tiered by attack damage)",
                        "伤害 < 7 进一阶，7-19 进二阶，> 19 进三阶；每个舱最多一把(Damage < 7 goes to tier I, 7-19 to tier II, > 19 to tier III; at most one per capsule)")
                .defineListAllowEmpty("bladeNamespaces",
                        List.of("slashblade", "slashblade_addon", "tcpl"),
                        value -> value instanceof String);
        FILL_TARGET = builder
                .comment("开舱后目标填充率，0-1；不足的部分用同一阶的模组物品补满(Target fill ratio after opening; remaining slots are topped up with mod items of the same tier)",
                        "1.0 会把 324 格全部塞满，0 则不补(1.0 fills all 324 slots, 0 disables the top-up)")
                .defineInRange("fillTarget", 0.6D, 0.0D, 1.0D);
        MOD_LOOT_EXCLUDED_NAMESPACES = builder
                .comment("排除在随机模组物品池之外的模组命名空间，不区分大小写的子串匹配(Mod namespaces excluded from the random mod item pool, case-insensitive substring match)",
                        "默认排除枪械模组，因为它们的枪、配件和弹药需要 NBT 数据才能运作(Gun mods are excluded by default because their guns, attachments and ammo need NBT data to work)",
                        "安装了 TaCZ 时，TaCZ 联动会自动用有效的枪械填充返回舱(the TaCZ integration already fills the capsule with valid guns when present)")
                .defineListAllowEmpty("excludedModNamespaces",
                        List.of("tacz", "lrtactical", "gunsmithlib",
                                "slashblade", "slashblade_addon", "tcpl"),
                        value -> value instanceof String);
        MOD_LOOT_EXCLUDED_ITEMS = builder
                .comment("按完整物品 ID 排除，例：\"srparasites:some_item\"(Exact item ids excluded from the random mod item pool)",
                        "模组刷怪蛋、NBT 驱动道具等自动过滤漏掉的物品可以写在这里(Use this for spawn eggs or NBT driven items that slip through the automatic filters)")
                .defineListAllowEmpty("excludedItems", List.of(), value -> value instanceof String);
        builder.pop();

        builder.push("boom");
        BOOM_POWER = builder
                .comment("巡航弹爆炸威力(Explosion power of the cruise bomb)",
                        "默认配置不破坏地形，该数值只决定伤害范围(The default config keeps terrain intact, so this only decides the damage radius)")
                .defineInRange("power", 1.8D, 0.0D, 16.0D);
        BOOM_DESTROY_TERRAIN = builder
                .comment("巡航弹是否破坏地形(Whether the cruise bomb destroys terrain)")
                .define("destroyTerrain", false);
        BOOM_DAMAGE = builder
                .comment("命中锚点二型时的爆炸伤害(Explosion damage when the bomb reaches the anchor)")
                .defineInRange("damage", 500.0D, 0.0D, 1_000_000.0D);
        BOOM_TRUE_DAMAGE = builder
                .comment("提前撞到方块或实体时的真伤(True damage when the bomb hits a block or entity before the anchor)")
                .defineInRange("trueDamage", 500.0D, 0.0D, 1_000_000.0D);
        BOOM_MAX_LIFETIME_TICKS = builder
                .comment("巡航弹最长飞行时间，超时自爆；默认 1200 tick = 1 分钟(Maximum flight time in ticks before the bomb self destructs; 1200 ticks = 1 minute)")
                .defineInRange("maxLifetimeTicks", 1200, 40, 12000);
        BOOM_CHUNK_LOADING = builder
                .comment("PERF. 是否为飞行中的巡航弹强制加载它所在的区块(Whether a flying cruise bomb force loads its own chunk)",
                        "关掉它可以省下大量 TPS，代价是：弹丸飞出玩家模拟距离后会停在未加载的区块里，直到玩家靠近(Same trade off as Superb Warfare's projectile_chunk_loading: turning it off saves a lot of TPS, but a round that leaves the simulated area simply stops until a player comes near)",
                        "齐射规模大或安装了弹幕类模组时建议关闭(Recommended off for large volleys or bullet heavy modpacks)")
                .define("chunkLoading", true);
        builder.pop();

        builder.push("vehicle_ammo");
        VEHICLE_AMMO_ENABLED = builder
                .comment("是否启用载具弹药优化(Whether the vehicle ammo optimizations are enabled)")
                .define("vehicleAmmoEnabled", true);
        builder.pop();


        builder.push("equipment");
    PURSUIT_DRAIN_AFTER = builder
            .comment("第几次追击开始每 tick 扣最大生命(The pursuit activation that starts draining max health)")
            .defineInRange("pursuitDrainAfter", 3, 1, 100);
    PURSUIT_DRAIN_PER_TICK = builder
            .comment("追击期间每 tick 扣除的最大生命值(Max health removed per tick while pursuit is active)")
            .defineInRange("pursuitDrainPerTick", 1, 0, 100);
    ANCHOR_GUARD_WHITELIST = builder
            .comment("允许的位移物品，使用后短时间内不会被反制(Self displacement items that bypass the guard)")
            .defineListAllowEmpty("anchorGuardWhitelist",
                    List.of("minecraft:ender_pearl", "minecraft:chorus_fruit"),
                    entry -> entry instanceof String);
    ANCHOR_GUARD_BOSSES = builder
            .comment("Boss 仅位移被拦，不会被抽血、震荡或冻结(Boss only has its displacement blocked; no drain, shock or freeze)")
            .defineListAllowEmpty("anchorGuardBosses",
                    List.of("minecraft:wither", "minecraft:ender_dragon"),
                    entry -> entry instanceof String);
        EQUIPMENT_BLOCKED_EFFECTS = builder
                .comment("无论是否被判定为正面效果都一律免疫的效果命名空间或完整 id，用于伪装成正面 buff 的负面效果(Effect namespaces or full ids always blocked, for debuffs disguised as buffs)")
                .defineListAllowEmpty("blockedEffects", List.of(), entry -> entry instanceof String);
        builder.pop();

        builder.push("dagger");
        builder.pop();

        builder.push("humanoid");
        builder.pop();

        SPEC = builder.build();
    }

    public static boolean shockEnabled() {
        return SHOCK_ENABLED.get();
    }

    public static boolean vehicleAmmoEnabled() {
        return VEHICLE_AMMO_ENABLED.get();
    }

    public static int containerSlots() {
        int requested = CONTAINER_SLOTS.get();
        return Math.max(9, requested - requested % 9);
    }

    public static double daggerAuraRadius() {
        return DAGGER_AURA_RADIUS.get();
    }

    public static double daggerAuraDamage() {
        return DAGGER_AURA_DAMAGE.get();
    }

    public static int daggerToxinChance() {
        return DAGGER_TOXIN_CHANCE.get();
    }

    public static int daggerToxinTicks() {
        return DAGGER_TOXIN_TICKS.get();
    }

    public static int daggerToxinRegenPercent() {
        return DAGGER_TOXIN_REGEN.get();
    }

    public static boolean daggerBossToxinImmune() {
        return DAGGER_BOSS_TOXIN_IMMUNE.get();
    }

    public static double boomRadius() {
        return BOOM_POWER.get() * BOOM_RADIUS_PER_POWER.get();
    }

    public static int spawnHeight() {
        return SPAWN_HEIGHT.get();
    }

    public static int mannedSpawnHeight() {
        return MANNED_SPAWN_HEIGHT.get();
    }

    public static boolean mannedFallRealistic() {
        return MANNED_FALL_REALISTIC.get();
    }

    public static boolean anchorGuardEnabled() {
        return ANCHOR_GUARD_ENABLED.get();
    }

    public static boolean anchorGuardTeleport() {
        return ANCHOR_GUARD_TELEPORT.get();
    }

    public static boolean anchorGuardDebug() {
        return ANCHOR_GUARD_DEBUG.get();
    }

    public static boolean anchorGuardModBlocklist() {
        return !"allowlist".equalsIgnoreCase(ANCHOR_GUARD_MOD_MODE.get());
    }

    public static java.util.List<? extends String> anchorGuardMods() {
        return ANCHOR_GUARD_MODS.get();
    }

    public static int anchorGuardLoginGraceTicks() {
        return ANCHOR_GUARD_LOGIN_GRACE.get();
    }

    public static int pursuitDrainAfter() {
        return PURSUIT_DRAIN_AFTER.get();
    }

    public static int pursuitDrainPerTick() {
        return PURSUIT_DRAIN_PER_TICK.get();
    }

    public static boolean anchorGuardBoss(String entityId) {
        for (String entry : ANCHOR_GUARD_BOSSES.get()) {
            if (entry != null && entry.equals(entityId)) {
                return true;
            }
        }
        return false;
    }

    public static boolean anchorGuardReflect() {
        return ANCHOR_GUARD_REFLECT.get();
    }

    public static boolean anchorGuardWhitelisted(String itemId) {
        for (String entry : ANCHOR_GUARD_WHITELIST.get()) {
            if (entry != null && entry.equals(itemId)) {
                return true;
            }
        }
        return false;
    }

    public static double mannedCruiseSpeed() {
        return mannedFallRealistic() ? MANNED_REALISTIC_SPEED.get() : MANNED_CRUISE_SPEED.get();
    }

    public static int mannedHorizontalDistance() {
        return mannedFallRealistic() ? MANNED_HORIZONTAL_DISTANCE.get() : 0;
    }

    public static int mannedHorizontalStart() {
        return MANNED_HORIZONTAL_START.get();
    }

    public static int designatorMaxCharge() {
        return DESIGNATOR_MAX_CHARGE.get();
    }

    private Config() {
    }
}
