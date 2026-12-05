package com.nightwatch.stalker;

import com.nightwatch.stalker.config.StalkerClientConfig;
import com.nightwatch.stalker.config.StalkerConfig;
import com.nightwatch.stalker.network.ModNetwork;
import com.nightwatch.stalker.registry.ModEntities;
import com.nightwatch.stalker.registry.ModItems;
import com.nightwatch.stalker.registry.ModSounds;
import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(StalkerMod.MODID)
public class StalkerMod {
    public static final String MODID = "stalkermod";
    public static final Logger LOGGER = LogUtils.getLogger();

    public StalkerMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModSounds.SOUNDS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        modBus.addListener(this::commonSetup);

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, StalkerConfig.SPEC, "stalkermod-common.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, StalkerClientConfig.SPEC, "stalkermod-client.toml");
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }
}
