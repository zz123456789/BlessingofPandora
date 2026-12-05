package com.blessingofpandora.network;

import com.blessingofpandora.client.ClientReversalPermission;
import net.minecraft.network.FriendlyByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public final class ReversalStateS2CPacket
 implements CustomPacketPayload
{
    public static final Type<ReversalStateS2CPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("blessingofpandora", "reversal_state_s2c"));
    public static final StreamCodec<FriendlyByteBuf, ReversalStateS2CPacket> STREAM_CODEC = StreamCodec.of((buf, value) -> encode(value, buf), ReversalStateS2CPacket::decode);
    @Override public Type<ReversalStateS2CPacket> type() { return TYPE; }

    private final UUID playerId;
    private final boolean[] allowed;
    private final int sixthCurseState;
    private final long sixthAbsorbedExperience;
    private final long firstKillFailures;
    private final long fifthKillFailures;

    public ReversalStateS2CPacket(
            UUID playerId,
            boolean[] allowed,
            int sixthCurseState,
            long sixthAbsorbedExperience,
            long firstKillFailures,
            long fifthKillFailures)
    {
        this.playerId = playerId;
        this.allowed = allowed;
        this.sixthCurseState = sixthCurseState;
        this.sixthAbsorbedExperience = sixthAbsorbedExperience;
        this.firstKillFailures = Math.max(0L, firstKillFailures);
        this.fifthKillFailures = Math.max(0L, fifthKillFailures);
    }

    public static void encode(ReversalStateS2CPacket message, FriendlyByteBuf buffer)
    {
        buffer.writeUUID(message.playerId);
        buffer.writeVarInt(message.allowed.length);
        for (boolean value : message.allowed)
        {
            buffer.writeBoolean(value);
        }
        buffer.writeVarInt(message.sixthCurseState);
        buffer.writeLong(message.sixthAbsorbedExperience);
        buffer.writeLong(message.firstKillFailures);
        buffer.writeLong(message.fifthKillFailures);
    }

    public static ReversalStateS2CPacket decode(FriendlyByteBuf buffer)
    {
        UUID playerId = buffer.readUUID();
        int size = buffer.readVarInt();
        if (size != 7)
        {
            throw new IllegalArgumentException("Invalid reversal permission count: " + size);
        }
        boolean[] allowed = new boolean[size];
        for (int i = 0; i < size; i++)
        {
            allowed[i] = buffer.readBoolean();
        }
        int sixthCurseState = buffer.readVarInt();
        long sixthAbsorbedExperience = buffer.readLong();
        long firstKillFailures = buffer.readLong();
        long fifthKillFailures = buffer.readLong();
        return new ReversalStateS2CPacket(
                playerId, allowed, sixthCurseState, sixthAbsorbedExperience,
                firstKillFailures, fifthKillFailures);
    }

    public static void handle(
            ReversalStateS2CPacket message, IPayloadContext context)
    {
        context.enqueueWork(() -> {
            if (context.flow() == net.minecraft.network.protocol.PacketFlow.CLIENTBOUND)
            {
                ClientReversalPermission.setStates(
                        message.allowed,
                        message.sixthCurseState,
                        message.sixthAbsorbedExperience,
                        message.firstKillFailures,
                        message.fifthKillFailures);
            }
        });
    }
}
