package com.nightwatch.stalker.client;

import com.nightwatch.stalker.config.StalkerClientConfig;
import com.nightwatch.stalker.network.ScarePacket;
import com.nightwatch.stalker.network.ScareType;
import com.nightwatch.stalker.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;

import java.util.Random;

/** Client-side scare state. Only touched on the client thread. */
public class ClientScareHandler {
    public static final int IMAGE_VARIANTS = 3;
    private static final Random RANDOM = new Random();

    public static ScareType type = ScareType.TREMOR;
    public static int remaining;
    public static int total = 1;
    public static int variant;
    public static float intensity = 1.0F;

    public static boolean active() {
        return remaining > 0;
    }

    public static void clear() {
        remaining = 0;
    }

    /** 0 -> 1 over the lifetime of the scare. */
    public static float life(float partialTick) {
        float elapsed = total - (remaining - partialTick);
        return Math.max(0.0F, Math.min(1.0F, elapsed / total));
    }

    /** Fades out over the last 30% of the scare. */
    public static float fade(float life) {
        return life > 0.7F ? (1.0F - life) / 0.3F : 1.0F;
    }

    public static void handle(ScarePacket m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (active() && m.type().ordinal() > type.ordinal()) return;   // don't interrupt a stronger scare

        type = m.type();
        total = Math.max(1, m.duration());
        remaining = total;
        intensity = m.intensity();
        variant = m.variant() >= 0 ? m.variant() % IMAGE_VARIANTS : RANDOM.nextInt(IMAGE_VARIANTS);

        float volume = StalkerClientConfig.SCARE_VOLUME.get().floatValue();
        SoundEvent sound = switch (type) {
            case FULL -> ModSounds.JUMPSCARE.get();
            case STING -> ModSounds.STING.get();
            case STATIC -> ModSounds.STATIC_BURST.get();
            default -> null;
        };
        if (sound != null && volume > 0.0F) {
            float pitch = 0.95F + RANDOM.nextFloat() * 0.1F;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
        }
    }
}
