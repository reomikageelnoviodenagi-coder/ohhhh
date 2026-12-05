package com.nightwatch.stalker.network;

import com.nightwatch.stalker.client.ClientScareHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> client: trigger a scare. variant -1 = random image. */
public record ScarePacket(ScareType type, int variant, int duration, float intensity) {

    public static void encode(ScarePacket m, FriendlyByteBuf buf) {
        buf.writeEnum(m.type);
        buf.writeVarInt(m.variant + 1);
        buf.writeVarInt(m.duration);
        buf.writeFloat(m.intensity);
    }

    public static ScarePacket decode(FriendlyByteBuf buf) {
        return new ScarePacket(buf.readEnum(ScareType.class), buf.readVarInt() - 1, buf.readVarInt(), buf.readFloat());
    }

    public static void handle(ScarePacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientScareHandler.handle(m)));
        ctx.get().setPacketHandled(true);
    }
}
