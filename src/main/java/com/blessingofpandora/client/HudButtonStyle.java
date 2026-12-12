package com.blessingofpandora.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** One pixel frame for row actions and the speed switch, tinted to match the surrounding HUD. */
enum HudButtonStyle
{
    PANDORA(0xFFD9A441, 0xFF223546, 0xFF3A556A, 0xFF4C657A, 0xFF587387, 0xFF18242D, 0xFF8F6B2F, 0xFFFFE5A8),
    LOVE(0xFFBC8298, 0xFF382934, 0xFF60424F, 0xFF6F4F60, 0xFF91677A, 0xFF251B24, 0xFF926275, 0xFFF1C8D6);

    static final int HEIGHT = 16;
    private final int edge, face, hoverFace, light, hoverLight, shadow, accent, text;

    HudButtonStyle(int edge, int face, int hoverFace, int light, int hoverLight, int shadow, int accent, int text)
    {
        this.edge = edge;
        this.face = face;
        this.hoverFace = hoverFace;
        this.light = light;
        this.hoverLight = hoverLight;
        this.shadow = shadow;
        this.accent = accent;
        this.text = text;
    }

    void draw(GuiGraphics graphics, Font font, int left, int top, int width,
              Component label, boolean enabled, boolean hovered)
    {
        int right = left + width;
        int bottom = top + HEIGHT;
        graphics.fill(left - 1, top - 1, right + 1, bottom + 1, enabled ? 0xFF101820 : 0xFF0A0D10);
        graphics.fill(left, top, right, bottom, enabled ? edge : 0xFF3A4046);
        graphics.fill(left + 1, top + 1, right - 1, bottom - 1,
                enabled ? (hovered ? hoverFace : face) : 0xFF25282C);
        if (enabled)
        {
            graphics.fill(left + 2, top + 2, right - 2, top + 3, hovered ? hoverLight : light);
            graphics.fill(left + 2, bottom - 3, right - 2, bottom - 2, shadow);
            graphics.fill(left + 2, top + 2, left + 3, bottom - 2, accent);
        }
        graphics.drawCenteredString(font, label, left + width / 2, top + (HEIGHT - 8) / 2,
                enabled ? (hovered ? 0xFFFFFFE6 : text) : 0xFF7A8288);
    }
}
