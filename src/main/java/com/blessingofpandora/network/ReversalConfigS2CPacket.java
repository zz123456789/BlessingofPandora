package com.blessingofpandora.network;

import com.blessingofpandora.ReversalSettings;
import com.blessingofpandora.BlessingOfPandoraConfig;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

public record ReversalConfigS2CPacket(ReversalSettings settings, boolean cordEnabled, int maxSameOrbCount,
                                      boolean curseEaterOffhand, boolean curseEaterBooks, boolean curseEaterTransferOnly)
{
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

    public static void handle(ReversalConfigS2CPacket message, Supplier<NetworkEvent.Context> supplier)
    {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ReversalSettings.setServerSettings(message.settings);
            BlessingOfPandoraConfig.setServerOrbRules(message.cordEnabled, message.maxSameOrbCount,
                    message.curseEaterOffhand, message.curseEaterBooks, message.curseEaterTransferOnly);
        });
        context.setPacketHandled(true);
    }
}
