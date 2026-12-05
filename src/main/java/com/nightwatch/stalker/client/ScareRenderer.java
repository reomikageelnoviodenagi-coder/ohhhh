package com.nightwatch.stalker.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.nightwatch.stalker.StalkerMod;
import com.nightwatch.stalker.config.StalkerClientConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import java.util.Random;

/** Draws the full-screen scare effects (images, flashes, static, vignette). */
public class ScareRenderer {
    private static final ResourceLocation[] IMAGES = new ResourceLocation[ClientScareHandler.IMAGE_VARIANTS];
    private static final Random R = new Random();

    static {
        for (int i = 0; i < IMAGES.length; i++) {
            IMAGES[i] = new ResourceLocation(StalkerMod.MODID, "textures/gui/jumpscare_" + i + ".png");
        }
    }

    public static void render(GuiGraphics g, float partialTick, int w, int h) {
        if (!ClientScareHandler.active()) return;
        float life = ClientScareHandler.life(partialTick);
        float fade = ClientScareHandler.fade(life);
        float intensity = ClientScareHandler.intensity;
        boolean flashes = StalkerClientConfig.ENABLE_FLASHES.get();
        boolean images = StalkerClientConfig.ENABLE_IMAGES.get();
        boolean shake = StalkerClientConfig.ENABLE_SHAKE.get();

        switch (ClientScareHandler.type) {
            case FULL -> {
                g.fill(0, 0, w, h, argb(fade, 0, 0, 0));
                if (images) {
                    float jx = shake ? (R.nextFloat() - 0.5F) * 18.0F * intensity * (1.0F - life) : 0;
                    float jy = shake ? (R.nextFloat() - 0.5F) * 18.0F * intensity * (1.0F - life) : 0;
                    drawImage(g, w, h, fade, 1.05F + 0.25F * life, jx, jy);
                } else {
                    g.fill(0, 0, w, h, argb(0.5F * fade, 120, 0, 0));
                }
                if (flashes && life < 0.10F) {
                    g.fill(0, 0, w, h, argb((1.0F - life / 0.10F) * 0.9F, 255, 255, 255));
                }
            }
            case STING -> {
                float a = (flashes ? 0.55F + 0.45F * R.nextFloat() : 0.8F) * fade;
                g.fill(0, 0, w, h, argb(0.30F * fade, 120, 0, 0));
                if (images) drawImage(g, w, h, a, 1.15F, 0, 0);
            }
            case STATIC -> {
                int count = 160;
                for (int i = 0; i < count; i++) {
                    int x = R.nextInt(w), y = R.nextInt(h);
                    int rw = 20 + R.nextInt(120), rh = 1 + R.nextInt(5);
                    int gray = 60 + R.nextInt(190);
                    g.fill(x, y, Math.min(w, x + rw), Math.min(h, y + rh),
                            argb(0.55F * fade, gray, gray, gray));
                }
                if (flashes) g.fill(0, 0, w, h, argb(0.12F * fade, 255, 255, 255));
            }
            case TREMOR -> {
                float a = 0.55F * Math.min(1.0F, intensity) * fade;
                g.fillGradient(0, 0, w, h / 3, argb(a, 0, 0, 0), 0x00000000);
                g.fillGradient(0, h * 2 / 3, w, h, 0x00000000, argb(a, 0, 0, 0));
                g.fill(0, 0, w, h, argb(a * 0.18F, 150, 0, 0));
            }
        }
    }

    private static void drawImage(GuiGraphics g, int w, int h, float alpha, float zoom, float jx, float jy) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(1.0F, 1.0F, 1.0F, Math.max(0.0F, Math.min(1.0F, alpha)));
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(w / 2.0F + jx, h / 2.0F + jy, 0.0F);
        ps.scale(zoom, zoom, 1.0F);
        ps.translate(-w / 2.0F, -h / 2.0F, 0.0F);
        g.blit(IMAGES[ClientScareHandler.variant % IMAGES.length], 0, 0, w, h, 0.0F, 0.0F, 1024, 576, 1024, 576);
        ps.popPose();
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    private static int argb(float a, int r, int gr, int b) {
        int ai = Math.max(0, Math.min(255, (int) (a * 255.0F)));
        return (ai << 24) | (r << 16) | (gr << 8) | b;
    }
}
