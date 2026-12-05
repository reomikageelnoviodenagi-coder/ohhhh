package com.nightwatch.stalker.client;

import com.nightwatch.stalker.StalkerMod;
import com.nightwatch.stalker.config.StalkerClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

/** Forge-bus client events: scare timer, camera shake, FOV punch, death-screen overlay. */
@Mod.EventBusSubscriber(modid = StalkerMod.MODID, value = Dist.CLIENT)
public class ClientForgeEvents {
    private static final Random R = new Random();

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase == TickEvent.Phase.END && ClientScareHandler.remaining > 0 && !Minecraft.getInstance().isPaused()) {
            ClientScareHandler.remaining--;
        }
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles e) {
        if (!ClientScareHandler.active() || !StalkerClientConfig.ENABLE_SHAKE.get()) return;
        float life = ClientScareHandler.life((float) e.getPartialTick());
        float base;
        switch (ClientScareHandler.type) {
            case FULL -> base = 6.0F;
            case STING -> base = 4.0F;
            case TREMOR -> base = 1.6F;
            default -> base = 0.8F;
        }
        float amp = base * ClientScareHandler.intensity * ClientScareHandler.fade(life);
        e.setYaw(e.getYaw() + (R.nextFloat() - 0.5F) * amp);
        e.setPitch(e.getPitch() + (R.nextFloat() - 0.5F) * amp);
        e.setRoll(e.getRoll() + (R.nextFloat() - 0.5F) * amp * 1.5F);
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov e) {
        if (!ClientScareHandler.active() || !StalkerClientConfig.ENABLE_SHAKE.get()) return;
        float life = ClientScareHandler.life((float) e.getPartialTick());
        double zoom = 0.0D;
        if (ClientScareHandler.type == com.nightwatch.stalker.network.ScareType.FULL) zoom = 20.0D;
        else if (ClientScareHandler.type == com.nightwatch.stalker.network.ScareType.STING) zoom = 10.0D;
        e.setFOV(e.getFOV() - zoom * Mth.sin(life * (float) Math.PI));
    }

    /** The HUD is drawn under the death screen, so redraw the scare on top of it. */
    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Post e) {
        if (e.getScreen() instanceof DeathScreen && ClientScareHandler.active()) {
            ScareRenderer.render(e.getGuiGraphics(), e.getPartialTick(), e.getScreen().width, e.getScreen().height);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        ClientScareHandler.clear();
    }
}
