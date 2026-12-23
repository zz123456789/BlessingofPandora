package com.blessingofpandora.client;

import com.blessingofpandora.PandoraCordContents;
import com.blessingofpandora.PandoraCordItem;
import com.blessingofpandora.PandoraCordMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

public final class PandoraCordScreen extends AbstractContainerScreen<PandoraCordMenu>
{
    private static final ResourceLocation CHEST =
            ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final int THREAD = 0xFF874336, THREAD_LIGHT = 0xFFC27255, THREAD_DARK = 0xFF60362B;
    private static final int GOLD = 0xFFDCA54C, GOLD_LIGHT = 0xFFFBE4A1;
    private static final int LABEL_WIDTH = 44;
    private int displayedCount = -1;
    private Language displayedLanguage;
    private List<FormattedCharSequence> countLines = List.of();

    public PandoraCordScreen(PandoraCordMenu menu, Inventory inventory, Component title)
    {
        super(menu, inventory, title);
        imageHeight = PandoraCordMenu.INVENTORY_Y + 82;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
    {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY)
    {
        int x = leftPos, y = topPos;
        // Reuse the active resource pack's chest border, slot bevel and player inventory.
        int bottom = imageHeight - 96;
        graphics.blit(CHEST, x, y, 0, 0, imageWidth, 17);
        for (int row = 17; row < bottom; row += 12)
            graphics.blit(CHEST, x, y + row, 0, 5, imageWidth, Math.min(12, bottom - row));
        graphics.blit(CHEST, x, y + bottom, 0, 126, imageWidth, 96);

        int cx = x + PandoraCordMenu.CENTER_X, cy = y + PandoraCordMenu.CENTER_Y;
        for (int sx = -1; sx <= 1; sx += 2)
        {
            for (int sy = -1; sy <= 1; sy += 2)
            {
                // Step the thread by whole pixels between adjacent sockets.
                for (int j = 0; j < 4; j++)
                {
                    int near = j * 6, far = 33 - j * 3;
                    int a = cx + sx * near, b = cy + sy * far;
                    int u = cx + sx * far, v = cy + sy * near;
                    int h = sx > 0 ? a : a - 6, k = sy > 0 ? v : v - 6;
                    graphics.fill(h, b - 2, h + 7, b + 2, THREAD_DARK);
                    graphics.fill(h, b - 1, h + 7, b + 1, THREAD_LIGHT);
                    graphics.fill(u - 2, k, u + 2, k + 7, THREAD_DARK);
                    graphics.fill(u - 1, k, u + 1, k + 7, THREAD_LIGHT);
                }
            }
        }
        knot(graphics, cx + 24, cy + 24);
        for (int i = 0; i < PandoraCordContents.SIZE; i++)
        {
            var slot = menu.getSlot(i);
            graphics.blit(CHEST, x + slot.x - 1, y + slot.y - 1, 7, 17, 18, 18);
        }
    }

    private static void knot(GuiGraphics g, int x, int y)
    {
        g.fill(x - 4, y - 2, x + 4, y + 3, THREAD_DARK);
        g.fill(x - 2, y - 4, x + 3, y + 4, THREAD_DARK);
        g.fill(x - 3, y - 1, x + 3, y + 2, GOLD);
        g.fill(x - 1, y - 3, x + 2, y + 3, GOLD);
        g.fill(x - 1, y - 1, x + 1, y + 1, GOLD_LIGHT);
        g.fill(x + 3, y + 2, x + 6, y + 6, THREAD);
        g.fill(x + 5, y + 5, x + 8, y + 9, THREAD_DARK);
        g.fill(x + 1, y + 4, x + 3, y + 9, THREAD);
        g.fill(x, y + 9, x + 4, y + 11, GOLD);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY)
    {
        int used = 0;
        for (int i = 0; i < PandoraCordContents.SIZE; i++) if (menu.getSlot(i).hasItem()) used++;
        Component current = Component.translatable(used == 0 ? "item.blessingofpandora.pandora_cord"
                : "item.blessingofpandora.pandora_cord.strand");
        var name = Language.getInstance().getVisualOrder(font.substrByWidth(current, imageWidth - 16));
        graphics.drawString(font, name, titleLabelX, titleLabelY, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
        if (used != displayedCount || displayedLanguage != Language.getInstance())
        {
            countLines = font.split(PandoraCordItem.countLabel(used), LABEL_WIDTH);
            displayedCount = used;
            displayedLanguage = Language.getInstance();
        }
        int y = PandoraCordMenu.CENTER_Y - (countLines.size() * (font.lineHeight + 1) - 1) / 2;
        int color = used == PandoraCordContents.SIZE ? 0x823721 : 0x54423A;
        for (var line : countLines)
        {
            graphics.drawString(font, line, PandoraCordMenu.CENTER_X - font.width(line) / 2, y, color, false);
            y += font.lineHeight + 1;
        }
    }
}
