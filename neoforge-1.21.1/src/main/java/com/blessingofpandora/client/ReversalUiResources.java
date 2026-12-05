package com.blessingofpandora.client;

import com.blessingofpandora.BlessingOfPandora;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = BlessingOfPandora.MODID, value = Dist.CLIENT,
        bus = EventBusSubscriber.Bus.MOD)
public final class ReversalUiResources
{
    private static volatile long revision;

    private ReversalUiResources() {}

    @SubscribeEvent
    public static void registerReloadListener(RegisterClientReloadListenersEvent event)
    {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> revision++);
    }

    public static long revision()
    {
        return revision;
    }
}
