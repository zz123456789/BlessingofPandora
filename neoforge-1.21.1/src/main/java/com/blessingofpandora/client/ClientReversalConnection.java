package com.blessingofpandora.client;

import com.blessingofpandora.BlessingOfPandora;
import com.blessingofpandora.ReversalSettings;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = BlessingOfPandora.MODID, value = Dist.CLIENT)
public final class ClientReversalConnection
{
    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event)
    {
        ReversalSettings.setServerSettings(null);
        com.blessingofpandora.BlessingOfPandoraConfig.clearServerCordRules();
        boolean[] allowed = new boolean[com.blessingofpandora.BlessingDefinitions.values().length];
        java.util.Arrays.fill(allowed, true);
        ClientReversalPermission.setStates(allowed, 0, 0, 0, 0);
    }
}
