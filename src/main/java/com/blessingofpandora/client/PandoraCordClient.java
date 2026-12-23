package com.blessingofpandora.client;

import com.blessingofpandora.BlessingOfPandora;
import com.blessingofpandora.PandoraCordItem;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = BlessingOfPandora.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class PandoraCordClient
{
    private PandoraCordClient() {}

    @SubscribeEvent
    public static void register(FMLClientSetupEvent event)
    {
        PandoraCordItem.setDetailKey(Screen::hasShiftDown, () -> net.minecraft.client.Minecraft.getInstance().player);
        event.enqueueWork(() -> MenuScreens.register(BlessingOfPandora.CORD_MENU.get(), PandoraCordScreen::new));
    }
}
