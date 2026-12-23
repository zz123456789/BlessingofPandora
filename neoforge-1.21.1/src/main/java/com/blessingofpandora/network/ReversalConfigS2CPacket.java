package com.blessingofpandora.network;

import com.blessingofpandora.ReversalSettings;
import com.blessingofpandora.BlessingOfPandoraConfig;
import net.minecraft.network.FriendlyByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

public record ReversalConfigS2CPacket(ReversalSettings settings, boolean cordEnabled, int maxSameOrbCount,
                                      boolean curseEaterOffhand, boolean curseEaterBooks, boolean curseEaterTransferOnly)
 implements CustomPacketPayload
{
    public static final Type<ReversalConfigS2CPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("blessingofpandora", "reversal_config_s2c"));
    public static final StreamCodec<FriendlyByteBuf, ReversalConfigS2CPacket> STREAM_CODEC = StreamCodec.of((buf, value) -> encode(value, buf), ReversalConfigS2CPacket::decode);
    @Override public Type<ReversalConfigS2CPacket> type() { return TYPE; }

    public ReversalConfigS2CPacket(ReversalSettings settings)
    {
        this(settings, BlessingOfPandoraConfig.cordEnabled(), BlessingOfPandoraConfig.maxSameOrbCount(),
                BlessingOfPandoraConfig.curseEaterOffhand(), BlessingOfPandoraConfig.curseEaterBooks(),
                BlessingOfPandoraConfig.curseEaterTransferOnly());
    }

    public static void encode(ReversalConfigS2CPacket message, FriendlyByteBuf buffer)
    {
        message.settings.encode(buffer);
        buffer.writeBoolean(message.cordEnabled);
        buffer.writeVarInt(message.maxSameOrbCount);
        buffer.writeByte((message.curseEaterOffhand ? 1 : 0) | (message.curseEaterBooks ? 2 : 0)
                | (message.curseEaterTransferOnly ? 4 : 0));
    }

    public static ReversalConfigS2CPacket decode(FriendlyByteBuf buffer)
    {
        var settings = ReversalSettings.decode(buffer);
        boolean enabled = buffer.readBoolean();
        int limit = buffer.readVarInt();
        int flags = buffer.readUnsignedByte();
        return new ReversalConfigS2CPacket(settings, enabled, limit, (flags & 1) != 0, (flags & 2) != 0, (flags & 4) != 0);
    }

    public static void handle(ReversalConfigS2CPacket message, IPayloadContext context)
    {
        context.enqueueWork(() -> {
            ReversalSettings.setServerSettings(message.settings);
            BlessingOfPandoraConfig.setServerOrbRules(message.cordEnabled, message.maxSameOrbCount,
                    message.curseEaterOffhand, message.curseEaterBooks, message.curseEaterTransferOnly);
        });
    }
}
