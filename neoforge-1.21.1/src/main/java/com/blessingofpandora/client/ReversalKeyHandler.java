package com.blessingofpandora.client;

import com.blessingofpandora.BlessingOfPandora;
import com.blessingofpandora.PandoraItemUtil;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(
        modid = BlessingOfPandora.MODID,
        value = Dist.CLIENT)
public final class ReversalKeyHandler
{
    private ReversalKeyHandler()
    {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event)
    {
        while (ReversalKeybindings.OPEN_REVERSAL_HUD.consumeClick())
        {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null
                    && PandoraItemUtil.isWearingPandoraHolder(minecraft.player))
            {
                ReversalHudClient.openGlobal();
            }
        }
    }
}
