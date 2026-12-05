package com.blessingofpandora.network;

import com.blessingofpandora.ReversalSettings;
import net.minecraft.network.FriendlyByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

public record ReversalConfigS2CPacket(ReversalSettings settings)
 implements CustomPacketPayload
{
    public static final Type<ReversalConfigS2CPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("blessingofpandora", "reversal_config_s2c"));
    public static final StreamCodec<FriendlyByteBuf, ReversalConfigS2CPacket> STREAM_CODEC = StreamCodec.of((buf, value) -> encode(value, buf), ReversalConfigS2CPacket::decode);
    @Override public Type<ReversalConfigS2CPacket> type() { return TYPE; }

    public static void encode(ReversalConfigS2CPacket message, FriendlyByteBuf buffer)
    {
        message.settings.encode(buffer);
    }

    public static ReversalConfigS2CPacket decode(FriendlyByteBuf buffer)
    {
        return new ReversalConfigS2CPacket(ReversalSettings.decode(buffer));
    }

    public static void handle(ReversalConfigS2CPacket message, IPayloadContext context)
    {
        context.enqueueWork(() -> ReversalSettings.setServerSettings(message.settings));
    }
}
