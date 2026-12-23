package com.blessingofpandora.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Shared frame for reversal actions and the movement speed switch. */
final class HudButtonStyle
{
    static final int HEIGHT = 16;

    private HudButtonStyle() {}

    static void draw(GuiGraphics graphics, Font font, int left, int top, int width,
                     Component label, boolean enabled, boolean hovered)
    {
        int right = left + width;
        int bottom = top + HEIGHT;
        graphics.fill(left - 1, top - 1, right + 1, bottom + 1, enabled ? 0xFF101820 : 0xFF0A0D10);
        graphics.fill(left, top, right, bottom, enabled ? 0xFFD9A441 : 0xFF3A4046);
        graphics.fill(left + 1, top + 1, right - 1, bottom - 1,
                enabled ? (hovered ? 0xFF3A556A : 0xFF223546) : 0xFF25282C);
        if (enabled)
        {
            graphics.fill(left + 2, top + 2, right - 2, top + 3, hovered ? 0xFF587387 : 0xFF4C657A);
            graphics.fill(left + 2, bottom - 3, right - 2, bottom - 2, 0xFF18242D);
            graphics.fill(left + 2, top + 2, left + 3, bottom - 2, 0xFF8F6B2F);
        }
        graphics.drawCenteredString(font, label, left + width / 2, top + (HEIGHT - 8) / 2,
                enabled ? (hovered ? 0xFFFFFFE6 : 0xFFFFE5A8) : 0xFF7A8288);
    }
}
