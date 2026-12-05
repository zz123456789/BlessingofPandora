package com.blessingofpandora.network;

import com.blessingofpandora.compat.love.LoveProgressEvents;
import net.minecraft.network.FriendlyByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/** Read-only, sender-scoped refresh. No UUID, item NBT or progression supplied by the client. */
public record LoveHudRequestC2SPacket()
 implements CustomPacketPayload
{
    public static final Type<LoveHudRequestC2SPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("blessingofpandora", "love_hud_request_c2s"));
    public static final StreamCodec<FriendlyByteBuf, LoveHudRequestC2SPacket> STREAM_CODEC = StreamCodec.of((buf, value) -> encode(value, buf), LoveHudRequestC2SPacket::decode);
    @Override public Type<LoveHudRequestC2SPacket> type() { return TYPE; }

    public static void encode(LoveHudRequestC2SPacket packet, FriendlyByteBuf buffer) {}
    public static LoveHudRequestC2SPacket decode(FriendlyByteBuf buffer) { return new LoveHudRequestC2SPacket(); }
    public static void handle(LoveHudRequestC2SPacket packet, IPayloadContext context)
    {
        context.enqueueWork(() -> {
            if (((net.minecraft.server.level.ServerPlayer) context.player()) != null) LoveProgressEvents.requestSync(((net.minecraft.server.level.ServerPlayer) context.player()));
        });
    }
}
