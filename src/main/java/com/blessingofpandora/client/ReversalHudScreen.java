package com.blessingofpandora.client;

import com.blessingofpandora.BlessingDefinitions;
import com.blessingofpandora.network.BlessingNetwork;
import com.blessingofpandora.network.ReversalToggleC2SPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.UUID;

@OnlyIn(Dist.CLIENT)
public class ReversalHudScreen extends ReversalHudScreenBase
{
    private static final Component ALLOWED = Component.translatable(
            "blessingofpandora.hud.permission.status",
            Component.translatable("blessingofpandora.hud.button.allowed").withStyle(ChatFormatting.GREEN));
    private static final Component DENIED = Component.translatable(
            "blessingofpandora.hud.permission.status",
            Component.translatable("blessingofpandora.hud.button.denied").withStyle(ChatFormatting.RED));
    private static final Component ALLOW = Component.translatable("blessingofpandora.hud.button.allow");
    private static final Component DENY = Component.translatable("blessingofpandora.hud.button.deny");

    private final BlessingDefinitions single;
    private final InteractionHand inspectedHand;

    public ReversalHudScreen()
    {
        super(
                Component.translatable("blessingofpandora.hud.title"),
                BlessingDefinitions.values());
        this.single = null;
        this.inspectedHand = null;
    }

    public ReversalHudScreen(BlessingDefinitions definition, InteractionHand inspectedHand)
    {
        super(
                Component.translatable(
                        "blessingofpandora.hud.permission.title",
                        Component.translatable(definition.nameKey())),
                new BlessingDefinitions[] { definition });
        this.single = definition;
        this.inspectedHand = inspectedHand;
    }

    public boolean isPermissionMode()
    {
        return true;
    }

    public BlessingDefinitions singleDefinition()
    {
        return single;
    }

    @Override
    protected Component condition(int index)
    {
        return ReversalLiveData.condition(definitions[index], inspectedHand);
    }

    private boolean isAllowed(int index)
    {
        // A detail screen has one row, but permissions always use the full seven-entry order.
        return ClientReversalPermission.isAllowed(definitions[index].ordinal());
    }

    @Override
    protected int minimumButtonWidth()
    {
        // Reserve both states so toggling never reflows the conditions or shifts the hitbox.
        return Math.max(Math.max(font.width(ALLOWED), font.width(DENIED)),
                Math.max(font.width(ALLOW), font.width(DENY)) + 10);
    }

    @Override
    protected Component buttonStatus(int index)
    {
        return isAllowed(index) ? ALLOWED : DENIED;
    }

    @Override
    protected Component buttonLabel(int index)
    {
        return isAllowed(index) ? DENY : ALLOW;
    }

    @Override
    protected boolean buttonEnabled(int index)
    {
        return true;
    }

    @Override
    protected void onButtonPressed(int index)
    {
        UUID playerId = Minecraft.getInstance().player == null
                ? null
                : Minecraft.getInstance().player.getUUID();
        if (playerId == null)
        {
            return;
        }
        BlessingNetwork.CHANNEL.sendToServer(
                new ReversalToggleC2SPacket(
                        playerId, definitions[index]));
    }
}
