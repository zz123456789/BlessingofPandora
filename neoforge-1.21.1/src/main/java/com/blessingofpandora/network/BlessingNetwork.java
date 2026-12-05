package com.blessingofpandora.network;

import com.blessingofpandora.LoveOrbRegistration;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.HandlerThread;

public final class BlessingNetwork
{
    private static final String PROTOCOL_VERSION = LoveOrbRegistration.enabledAtStartup()
            ? "8-allowMaidCompat=true" : "8-allowMaidCompat=false";

    private BlessingNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event)
    {
        var main = event.registrar(PROTOCOL_VERSION);
        main.playToServer(LoveHudRequestC2SPacket.TYPE, LoveHudRequestC2SPacket.STREAM_CODEC, LoveHudRequestC2SPacket::handle);
        main.playToClient(EternalLoveStateS2CPacket.TYPE, EternalLoveStateS2CPacket.STREAM_CODEC, EternalLoveStateS2CPacket::handle);
        main.playToClient(LoveProgressS2CPacket.TYPE, LoveProgressS2CPacket.STREAM_CODEC, LoveProgressS2CPacket::handle);
        main.playToClient(ReversalConfigS2CPacket.TYPE, ReversalConfigS2CPacket.STREAM_CODEC, ReversalConfigS2CPacket::handle);
        main.playToClient(ReversalStateS2CPacket.TYPE, ReversalStateS2CPacket.STREAM_CODEC, ReversalStateS2CPacket::handle);
        main.playToServer(ReversalActionC2SPacket.TYPE, ReversalActionC2SPacket.STREAM_CODEC, ReversalActionC2SPacket::handle);

        // Merge bursts into the bounded inbox without scheduling one server task per packet.
        var network = main.executesOn(HandlerThread.NETWORK);
        network.playToServer(ReversalToggleC2SPacket.TYPE, ReversalToggleC2SPacket.STREAM_CODEC, ReversalToggleC2SPacket::handle);
        network.playToServer(ReversalRequestC2SPacket.TYPE, ReversalRequestC2SPacket.STREAM_CODEC, ReversalRequestC2SPacket::handle);
    }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload message)
    {
        PacketDistributor.sendToPlayer(player, message);
    }

    public static void sendToServer(CustomPacketPayload message)
    {
        PacketDistributor.sendToServer(message);
    }

    public static void syncConfig(ServerPlayer player)
    {
        sendToPlayer(player, new ReversalConfigS2CPacket(
                com.blessingofpandora.ReversalSettings.capture()));
    }
}
