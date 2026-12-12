package com.blessingofpandora.client;

import com.blessingofpandora.MovementSpeedLimit;
import com.blessingofpandora.network.BlessingNetwork;
import com.blessingofpandora.network.ReversalToggleC2SPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

final class MovementSpeedLimitButton extends Button
{
    private static final Component ON = Component.translatable("blessingofpandora.hud.speed_limit.on");
    private static final Component OFF = Component.translatable("blessingofpandora.hud.speed_limit.off");

    private static final Component ENABLE = Component.translatable("blessingofpandora.hud.speed_limit.enable");
    private static final Component DISABLE = Component.translatable("blessingofpandora.hud.speed_limit.disable");
    private static final Component ACTIVE = Component.translatable("blessingofpandora.hud.speed_limit.status",
            Component.translatable("options.on").withStyle(ChatFormatting.GREEN));
    private static final Component INACTIVE = Component.translatable("blessingofpandora.hud.speed_limit.status",
            Component.translatable("options.off").withStyle(ChatFormatting.RED));
    private final HudButtonStyle style;
    private int statusWidth;

    MovementSpeedLimitButton(HudButtonStyle style)
    {
        super(0, 0, 100, HudButtonStyle.HEIGHT, OFF, button -> {
            var player = Minecraft.getInstance().player;
            if (player != null)
                BlessingNetwork.CHANNEL.sendToServer(ReversalToggleC2SPacket.speedLimit(player.getUUID()));
        }, DEFAULT_NARRATION);
        this.style = style;
        setTooltip(Tooltip.create(Component.translatable("blessingofpandora.hud.speed_limit.hint")));
    }

    @Override
    public Component getMessage()
    {
        return limitEnabled() ? ON : OFF;
    }

    private static boolean limitEnabled()
    {
        var player = Minecraft.getInstance().player;
        return player != null && MovementSpeedLimit.isEnabled(player);
    }

    void place(Font font, int right, int top, int availableWidth, int preferredWidth)
    {
        int width = Math.max(preferredWidth, Math.max(font.width(ENABLE), font.width(DISABLE)) + 10);
        statusWidth = Math.max(font.width(ACTIVE), font.width(INACTIVE)) + 8;
        // Keep a compact single button for very narrow layouts and large resource-pack fonts.
        if (width + statusWidth > availableWidth)
        {
            statusWidth = 0;
            width = Math.max(font.width(ON), font.width(OFF)) + 10;
        }
        setWidth(Math.min(availableWidth, width));
        setPosition(right - getWidth(), top);
    }

    int statusLeft() { return getX() - statusWidth; }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
    {
        Font font = Minecraft.getInstance().font;
        boolean enabled = limitEnabled();
        Component label = enabled ? ON : OFF;
        if (statusWidth > 0)
        {
            graphics.drawString(font, enabled ? ACTIVE : INACTIVE, statusLeft(), getY() + (getHeight() - 8) / 2,
                    style == HudButtonStyle.LOVE ? 0xFFE7DADD : 0xFFCBD9E6);
            label = enabled ? DISABLE : ENABLE;
        }
        style.draw(graphics, font, getX(), getY(), getWidth(), label, active, isHoveredOrFocused());
    }
}
