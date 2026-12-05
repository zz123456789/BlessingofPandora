package com.blessingofpandora.client;

import com.blessingofpandora.BlessingOfPandora;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(
        modid = BlessingOfPandora.MODID,
        value = Dist.CLIENT,
        bus = EventBusSubscriber.Bus.MOD)
public final class ReversalKeybindings
{
    public static final KeyMapping OPEN_REVERSAL_HUD = new KeyMapping(
            "key.blessingofpandora.open",
            GLFW.GLFW_KEY_P,
            "key.categories.blessingofpandora");

    private ReversalKeybindings()
    {
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event)
    {
        event.register(OPEN_REVERSAL_HUD);
    }
}
