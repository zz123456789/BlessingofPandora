package com.blessingofpandora.client;

import com.blessingofpandora.MovementSpeedLimit;
import com.blessingofpandora.network.BlessingNetwork;
import com.blessingofpandora.network.ReversalToggleC2SPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

final class MovementSpeedLimitButton extends Button
{
    private static final Component ON = Component.translatable("blessingofpandora.hud.speed_limit.on");
    private static final Component OFF = Component.translatable("blessingofpandora.hud.speed_limit.off");

    MovementSpeedLimitButton()
    {
        super(0, 0, 100, 18, OFF, button -> {
            var player = Minecraft.getInstance().player;
            if (player != null)
                BlessingNetwork.CHANNEL.sendToServer(ReversalToggleC2SPacket.speedLimit(player.getUUID()));
        }, DEFAULT_NARRATION);
        setTooltip(Tooltip.create(Component.translatable("blessingofpandora.hud.speed_limit.hint")));
    }

    @Override
    public Component getMessage()
    {
        var player = Minecraft.getInstance().player;
        return player != null && MovementSpeedLimit.isEnabled(player) ? ON : OFF;
    }

    void place(Font font, int right, int top, int availableWidth)
    {
        setWidth(Math.min(availableWidth, Math.max(font.width(ON), font.width(OFF)) + 14));
        setPosition(right - getWidth(), top);
    }
}
