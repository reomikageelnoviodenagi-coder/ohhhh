package com.nightwatch.stalker.network;

import com.nightwatch.stalker.StalkerMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public class ModNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(StalkerMod.MODID, "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        CHANNEL.registerMessage(0, ScarePacket.class, ScarePacket::encode, ScarePacket::decode,
                ScarePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    /** Sends a scare to ONE player (multiplayer-safe: only the haunted player sees it). */
    public static void sendScare(ServerPlayer player, ScareType type, int variant, int duration, float intensity) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScarePacket(type, variant, duration, intensity));
    }
}
