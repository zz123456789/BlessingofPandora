package com.blessingofpandora;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = BlessingOfPandora.MODID)
public class BlessingNotices
{
    private static final Map<UUID, Notice> ACTIVE_NOTICES = new HashMap<>();

    private record Notice(Component message, long endTick, long lastSentTick) {}

    public static void show(Player player, Component message)
    {
        long now = player.level().getGameTime();
        ACTIVE_NOTICES.put(player.getUUID(), new Notice(message, now + 160L, now));
        player.displayClientMessage(message, true);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event)
    {
        Player player = event.getEntity();
        if (player.level().isClientSide)
        {
            return;
        }

        UUID id = player.getUUID();
        Notice notice = ACTIVE_NOTICES.get(id);
        if (notice == null)
        {
            return;
        }

        long now = player.level().getGameTime();
        if (now >= notice.endTick())
        {
            ACTIVE_NOTICES.remove(id);
            return;
        }

        if (now - notice.lastSentTick() >= 10L)
        {
            player.displayClientMessage(notice.message(), true);
            ACTIVE_NOTICES.put(id, new Notice(notice.message(), notice.endTick(), now));
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event)
    {
        ACTIVE_NOTICES.remove(event.getEntity().getUUID());
    }
}
