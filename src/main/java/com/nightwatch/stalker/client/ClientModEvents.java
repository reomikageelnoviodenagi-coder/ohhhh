package com.nightwatch.stalker.client;

import com.nightwatch.stalker.StalkerMod;
import com.nightwatch.stalker.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StalkerMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModEntities.STALKER.get(), StalkerRenderer::new);
    }

    @SubscribeEvent
    public static void onOverlays(RegisterGuiOverlaysEvent e) {
        e.registerAboveAll("stalker_scare", (gui, graphics, partialTick, width, height) -> {
            if (Minecraft.getInstance().screen instanceof DeathScreen) return;   // drawn by ClientForgeEvents instead
            ScareRenderer.render(graphics, partialTick, width, height);
        });
    }
}
