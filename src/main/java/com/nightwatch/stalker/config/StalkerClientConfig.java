package com.nightwatch.stalker.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Per-player comfort settings (config/stalkermod-client.toml). */
public final class StalkerClientConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue ENABLE_IMAGES;
    public static final ForgeConfigSpec.BooleanValue ENABLE_FLASHES;
    public static final ForgeConfigSpec.BooleanValue ENABLE_SHAKE;
    public static final ForgeConfigSpec.DoubleValue SCARE_VOLUME;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        ENABLE_IMAGES = b.comment("Show full-screen jumpscare images").define("jumpscareImages", true);
        ENABLE_FLASHES = b.comment("Bright flashes and flicker (turn off for photosensitivity)").define("flashingEffects", true);
        ENABLE_SHAKE = b.comment("Camera shake and zoom").define("screenShake", true);
        SCARE_VOLUME = b.comment("Volume of jumpscare sounds").defineInRange("scareVolume", 1.0D, 0.0D, 1.0D);
        SPEC = b.build();
    }

    private StalkerClientConfig() {}
}
