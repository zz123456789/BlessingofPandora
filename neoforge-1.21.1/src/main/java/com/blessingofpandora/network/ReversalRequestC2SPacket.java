package com.blessingofpandora.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public final class ReversalRequestC2SPacket
 implements CustomPacketPayload
{
    public static final Type<ReversalRequestC2SPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("blessingofpandora", "reversal_request_c2s"));
    public static final StreamCodec<FriendlyByteBuf, ReversalRequestC2SPacket> STREAM_CODEC = StreamCodec.of((buf, value) -> encode(value, buf), ReversalRequestC2SPacket::decode);
    @Override public Type<ReversalRequestC2SPacket> type() { return TYPE; }

    private final UUID playerId;

    public ReversalRequestC2SPacket(UUID playerId)
    {
        this.playerId = playerId;
    }

    public static void encode(ReversalRequestC2SPacket message, FriendlyByteBuf buffer)
    {
        buffer.writeUUID(message.playerId);
    }

    public static ReversalRequestC2SPacket decode(FriendlyByteBuf buffer)
    {
        return new ReversalRequestC2SPacket(buffer.readUUID());
    }

    public static void handle(
            ReversalRequestC2SPacket message, IPayloadContext context)
    {
        ReversalClientRequests.request(((net.minecraft.server.level.ServerPlayer) context.player()), message.playerId);
    }
}
