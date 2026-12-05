package com.nightwatch.stalker.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Server-side / gameplay config (config/stalkermod-common.toml). */
public final class StalkerConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.IntValue INITIAL_DELAY;
    public static final ForgeConfigSpec.IntValue RESPAWN_DELAY;
    public static final ForgeConfigSpec.IntValue STALK_SECONDS;
    public static final ForgeConfigSpec.IntValue MIN_STALK_SECONDS;
    public static final ForgeConfigSpec.IntValue ESCALATION;
    public static final ForgeConfigSpec.IntValue SPAWN_MIN_DIST;
    public static final ForgeConfigSpec.IntValue SPAWN_MAX_DIST;
    public static final ForgeConfigSpec.IntValue JUMPSCARE_COOLDOWN;
    public static final ForgeConfigSpec.IntValue RETREAT_SECONDS;
    public static final ForgeConfigSpec.IntValue CHARM_RETREAT_SECONDS;
    public static final ForgeConfigSpec.DoubleValue MAX_HEALTH;
    public static final ForgeConfigSpec.DoubleValue ATTACK_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue HUNT_SPEED;
    public static final ForgeConfigSpec.DoubleValue RETREAT_CHANCE;
    public static final ForgeConfigSpec.BooleanValue OVERWORLD_ONLY;
    public static final ForgeConfigSpec.BooleanValue NIGHT_ONLY;
    public static final ForgeConfigSpec.BooleanValue TARGET_CREATIVE;
    public static final ForgeConfigSpec.BooleanValue BREAK_DOORS;
    public static final ForgeConfigSpec.BooleanValue RELENTLESS;
    public static final ForgeConfigSpec.BooleanValue DARKNESS_PULSES;
    public static final ForgeConfigSpec.BooleanValue DISTURB_SLEEP;
    public static final ForgeConfigSpec.BooleanValue LUNGE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment("When and where the stalker appears").push("spawning");
        INITIAL_DELAY = b.comment("Seconds after joining before the first stalker appears")
                .defineInRange("initialDelaySeconds", 90, 0, 86400);
        RESPAWN_DELAY = b.comment("Seconds before a new stalker after the old one was killed / you died")
                .defineInRange("respawnDelaySeconds", 240, 0, 86400);
        SPAWN_MIN_DIST = b.comment("Minimum spawn distance from the player (blocks)")
                .defineInRange("spawnMinDistance", 28, 10, 120);
        SPAWN_MAX_DIST = b.comment("Maximum spawn distance from the player (blocks)")
                .defineInRange("spawnMaxDistance", 40, 12, 150);
        OVERWORLD_ONLY = b.comment("Only haunt players in the Overworld").define("overworldOnly", true);
        NIGHT_ONLY = b.comment("Only spawn at night").define("nightOnly", false);
        TARGET_CREATIVE = b.comment("Also haunt players in creative mode").define("targetCreative", false);
        b.pop();

        b.comment("Behaviour and escalation").push("behaviour");
        STALK_SECONDS = b.comment("How long the stalking phase lasts before the hunt begins (first encounter)")
                .defineInRange("stalkSeconds", 75, 5, 3600);
        MIN_STALK_SECONDS = b.comment("Stalking phase never gets shorter than this")
                .defineInRange("minStalkSeconds", 20, 3, 3600);
        ESCALATION = b.comment("Each encounter shortens the stalking phase by this many seconds")
                .defineInRange("escalationPerEncounterSeconds", 10, 0, 600);
        HUNT_SPEED = b.comment("Speed multiplier while hunting (1.0 = base, ~1.25 matches a sprinting player)")
                .defineInRange("huntSpeedMultiplier", 1.2D, 0.5D, 3.0D);
        RELENTLESS = b.comment("If it loses you, it teleports back to your trail instead of giving up")
                .define("relentless", true);
        BREAK_DOORS = b.comment("Break wooden doors that block its path").define("breakDoors", true);
        DARKNESS_PULSES = b.comment("Apply short Darkness pulses when it is close").define("darknessPulses", true);
        DISTURB_SLEEP = b.comment("It wakes you from bed with a scare when it is nearby")
                .define("disturbSleep", true);
        LUNGE = b.comment("It leaps at you when it gets within a few blocks while hunting")
                .define("lungeAttack", true);
        b.pop();

        b.comment("Combat").push("combat");
        MAX_HEALTH = b.defineInRange("maxHealth", 120.0D, 10.0D, 2000.0D);
        ATTACK_DAMAGE = b.comment("Damage per hit (2.0 = one heart)").defineInRange("attackDamage", 8.0D, 1.0D, 100.0D);
        JUMPSCARE_COOLDOWN = b.comment("Seconds between full-screen jumpscares (a lethal hit always triggers one)")
                .defineInRange("jumpscareCooldownSeconds", 20, 0, 3600);
        RETREAT_CHANCE = b.comment("Chance it teleports away and re-stalks when you hurt it")
                .defineInRange("retreatChanceOnHurt", 0.2D, 0.0D, 1.0D);
        RETREAT_SECONDS = b.defineInRange("retreatSeconds", 45, 5, 3600);
        CHARM_RETREAT_SECONDS = b.comment("How long a Banishing Charm keeps it away")
                .defineInRange("charmRetreatSeconds", 90, 5, 3600);
        b.pop();

        SPEC = b.build();
    }

    private StalkerConfig() {}
}
