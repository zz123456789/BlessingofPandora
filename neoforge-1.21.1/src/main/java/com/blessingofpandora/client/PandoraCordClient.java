package com.blessingofpandora.client;

import com.blessingofpandora.BlessingOfPandora;
import com.blessingofpandora.PandoraCordItem;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = BlessingOfPandora.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class PandoraCordClient
{
    private PandoraCordClient() {}

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event)
    {
        PandoraCordItem.setDetailKey(Screen::hasShiftDown, () -> net.minecraft.client.Minecraft.getInstance().player);
        event.register(BlessingOfPandora.CORD_MENU.get(), PandoraCordScreen::new);
    }
}
