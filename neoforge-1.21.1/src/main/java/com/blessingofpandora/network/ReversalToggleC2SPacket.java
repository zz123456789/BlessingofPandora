package com.blessingofpandora.network;

import com.blessingofpandora.BlessingDefinitions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public final class ReversalToggleC2SPacket
 implements CustomPacketPayload
{
    public static final Type<ReversalToggleC2SPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("blessingofpandora", "reversal_toggle_c2s"));
    public static final StreamCodec<FriendlyByteBuf, ReversalToggleC2SPacket> STREAM_CODEC = StreamCodec.of((buf, value) -> encode(value, buf), ReversalToggleC2SPacket::decode);
    @Override public Type<ReversalToggleC2SPacket> type() { return TYPE; }

    private static final BlessingDefinitions[] DEFINITIONS = BlessingDefinitions.values();
    private static final String SPEED_LIMIT = "movement_speed_limit";
    private final UUID playerId;
    private final String definitionId;

    public ReversalToggleC2SPacket(UUID playerId, BlessingDefinitions definition)
    {
        this(playerId, definition.id());
    }

    private ReversalToggleC2SPacket(UUID playerId, String definitionId)
    {
        this.playerId = playerId;
        this.definitionId = definitionId;
    }

    public static ReversalToggleC2SPacket speedLimit(UUID playerId)
    {
        return new ReversalToggleC2SPacket(playerId, SPEED_LIMIT);
    }

    public static void encode(ReversalToggleC2SPacket message, FriendlyByteBuf buffer)
    {
        buffer.writeUUID(message.playerId);
        buffer.writeUtf(message.definitionId);
    }

    public static ReversalToggleC2SPacket decode(FriendlyByteBuf buffer)
    {
        return new ReversalToggleC2SPacket(
                buffer.readUUID(), buffer.readUtf(32));
    }

    public static void handle(
            ReversalToggleC2SPacket message, IPayloadContext context)
    {
        ServerPlayer player = (ServerPlayer) context.player();
        if (SPEED_LIMIT.equals(message.definitionId))
            ReversalClientRequests.toggleSpeedLimit(player, message.playerId);
        else
            ReversalClientRequests.toggle(player, message.playerId, findDefinition(message.definitionId));
    }

    private static BlessingDefinitions findDefinition(String id)
    {
        for (BlessingDefinitions definition : DEFINITIONS)
        {
            if (definition.id().equals(id))
            {
                return definition;
            }
        }
        return null;
    }
}
