package com.blessingofpandora.mixin;

import com.blessingofpandora.BlessingDefinitions;
import com.blessingofpandora.client.BlessingAdvancementStyle;
import java.util.List;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AdvancementWidget.class)
public abstract class BlessingAdvancementWidgetMixin
{
    @Shadow @Final private AdvancementNode advancementNode;
    @Shadow @Final @Mutable private int width;
    @Shadow @Final @Mutable private List<FormattedCharSequence> description;
    @Shadow @Final @Mutable private int x;
    @Shadow @Final @Mutable private int y;
    @Shadow @Final private List<AdvancementWidget> children;
    // Seven 26px frames fit the vanilla 113px viewport without scrolling.
    @Unique private static final int blessingofpandora$radius = 42;
    @Unique private static final int blessingofpandora$centerX = 2 * blessingofpandora$radius;
    @Unique private static final int blessingofpandora$centerY = blessingofpandora$radius;
    @Unique private boolean blessingofpandora$customLink;
    @Unique private Quaternionf blessingofpandora$spoke;

    @Shadow
    private List<FormattedText> findOptimalLines(Component text, int contentWidth)
    {
        throw new AssertionError();
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void blessingofpandora$layout(AdvancementTab tab, Minecraft minecraft,
                                                      AdvancementNode node, DisplayInfo display,
                                                      CallbackInfo ci)
    {
        if (!BlessingAdvancementStyle.isStyled(node.holder()))
        {
            return;
        }

        // Position before the tab records its scroll bounds. Hit testing uses the same coordinates.
        var root = node.root().holder().id();
        if ("blessingofpandora".equals(root.getNamespace()) && "root".equals(root.getPath()))
        {
            String path = node.holder().id().getPath();
            if (path.equals("bracelet/prologue") || path.equals("bracelet/epilogue"))
            {
                blessingofpandora$customLink = true;
                x = path.equals("bracelet/prologue") ? 0 : 2 * blessingofpandora$centerX;
                y = blessingofpandora$centerY;
            }
            else if (path.equals("root"))
            {
                x = blessingofpandora$centerX;
                y = blessingofpandora$centerY;
            }
            else if (path.startsWith("reversal/"))
            {
                var blessing = BlessingDefinitions.byId("blessing_of_" + path.substring("reversal/".length()));
                if (blessing != null)
                {
                    // Start at twelve o'clock, clockwise in curse order, independent of server order.
                    double angle = blessing.ordinal() * (2.0 * Math.PI / 7.0) - Math.PI / 2.0;
                    x = blessingofpandora$centerX + (int) Math.round(blessingofpandora$radius * Math.cos(angle));
                    y = blessingofpandora$centerY + (int) Math.round(blessingofpandora$radius * Math.sin(angle));
                    blessingofpandora$customLink = true;
                    blessingofpandora$spoke = new Quaternionf().rotationZ((float) angle);
                }
            }
        }

        // Vanilla derives the initial wrap width from the title. Two-character Chinese
        // names otherwise squeeze these descriptions into a tall, unreadable column.
        // Keep the existing space for long titles/progress and vanilla's line splitting,
        // language ordering and active resource-pack font measurements.
        int contentWidth = Math.max(130, width - 8);
        description = Language.getInstance().getVisualOrder(findOptimalLines(
                ComponentUtils.mergeStyles(display.getDescription().copy(),
                        Style.EMPTY.withColor(display.getType().getChatColor())), contentWidth));
        for (FormattedCharSequence line : description)
        {
            contentWidth = Math.max(contentWidth, minecraft.font.width(line));
        }
        width = contentWidth + 8;
    }

    // Draw only the seven spokes. Keep vanilla traversal for the bracelets and any extra children.
    @Inject(method = "drawConnectivity", at = @At("HEAD"), cancellable = true)
    private void blessingofpandora$drawLink(GuiGraphics graphics, int left, int top,
                                           boolean outline, CallbackInfo ci)
    {
        if (!blessingofpandora$customLink) return;
        if (blessingofpandora$spoke != null)
        {
            var pose = graphics.pose();
            pose.pushPose();
            // The frame starts three pixels to the right of the widget's logical position.
            pose.translate(left + blessingofpandora$centerX + 16, top + blessingofpandora$centerY + 13, 0);
            pose.mulPose(blessingofpandora$spoke);
            pose.translate(0.0F, -0.5F, 0.0F);
            int rim = outline ? 1 : 0;
            graphics.fill(0, -rim, blessingofpandora$radius, rim + 1, outline ? 0xFF000000 : 0xFFFFFFFF);
            pose.popPose();
        }
        for (AdvancementWidget child : children) child.drawConnectivity(graphics, left, top, outline);
        ci.cancel();
    }

    // The title uses the five-argument overload; description lines use the six-argument one.
    // Both the left- and right-opening hover layouts must retain the animated title.
    @Redirect(method = "drawHover", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;III)I"),
            require = 2, allow = 2)
    private int blessingofpandora$drawTitle(GuiGraphics graphics, Font font,
                                          FormattedCharSequence text, int x, int y, int color)
    {
        if (BlessingAdvancementStyle.isStyled(advancementNode.holder()))
        {
            return BlessingAdvancementStyle.drawTitle(graphics, font, text, x, y, color, true);
        }
        return graphics.drawString(font, text, x, y, color);
    }
}
