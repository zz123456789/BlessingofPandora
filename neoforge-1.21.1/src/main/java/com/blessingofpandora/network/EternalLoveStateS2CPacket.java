package com.blessingofpandora.network;

import net.minecraft.network.FriendlyByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import java.util.UUID;

/** Only equipment/visibility transitions are synchronized; the shader remains entirely client-side. */
public record EternalLoveStateS2CPacket(int entityId, UUID entityUuid, boolean active)
 implements CustomPacketPayload
{
    public static final Type<EternalLoveStateS2CPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("blessingofpandora", "eternal_love_state_s2c"));
    public static final StreamCodec<FriendlyByteBuf, EternalLoveStateS2CPacket> STREAM_CODEC = StreamCodec.of((buf, value) -> encode(value, buf), EternalLoveStateS2CPacket::decode);
    @Override public Type<EternalLoveStateS2CPacket> type() { return TYPE; }

    public static void encode(EternalLoveStateS2CPacket value, FriendlyByteBuf buf)
    {
        buf.writeVarInt(value.entityId); buf.writeUUID(value.entityUuid); buf.writeBoolean(value.active);
    }
    public static EternalLoveStateS2CPacket decode(FriendlyByteBuf buf)
    {
        return new EternalLoveStateS2CPacket(buf.readVarInt(), buf.readUUID(), buf.readBoolean());
    }
    public static void handle(EternalLoveStateS2CPacket value, IPayloadContext context)
    {
        context.enqueueWork(() -> {
            if (context.flow() == net.minecraft.network.protocol.PacketFlow.CLIENTBOUND)
                com.blessingofpandora.client.EternalLoveClient.receive(value);
        });
    }
}
