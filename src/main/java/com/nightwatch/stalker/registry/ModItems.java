package com.nightwatch.stalker.registry;

import com.nightwatch.stalker.StalkerMod;
import com.nightwatch.stalker.item.BanishingCharmItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, StalkerMod.MODID);

    public static final RegistryObject<Item> STALKER_SPAWN_EGG = ITEMS.register("stalker_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.STALKER, 0x0B0B0B, 0x9B0000, new Item.Properties()));

    public static final RegistryObject<Item> BANISHING_CHARM = ITEMS.register("banishing_charm",
            () -> new BanishingCharmItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
}
