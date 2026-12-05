package com.blessingofpandora;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import top.theillusivec4.curios.api.event.CurioCanEquipEvent;

@EventBusSubscriber(modid = BlessingOfPandora.MODID)
public final class PandoraBraceletHandler
{
    private PandoraBraceletHandler()
    {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event)
    {
        Player player = event.getEntity();
        if (player.level().isClientSide)
        {
            return;
        }
        PandoraProgress.onPlayerTick(player);
    }

    @SubscribeEvent
    public static void onEquip(CurioCanEquipEvent event)
    {
        if (event.getEntity().level().isClientSide)
        {
            return;
        }
        if (PandoraBraceletItem.isPandoraBracelet(event.getStack())
                && !PandoraBraceletItem.isOwner(event.getStack(), event.getEntity().getUUID()))
        {
            event.setEquipResult(TriState.FALSE);
        }
    }
}
