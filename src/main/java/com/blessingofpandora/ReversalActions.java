package com.blessingofpandora;

import com.mojang.logging.LogUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

public final class ReversalActions
{
    private static final Logger LOGGER = LogUtils.getLogger();

    private ReversalActions()
    {
    }

    public static boolean convertWornCurse(
            Player player, BlessingDefinitions definition)
    {
        if (!ReversalPermission.isAllowed(player, definition))
        {
            BlessingLogs.info(LOGGER, "[BlessingOfPandora] HUD conversion blocked by permission: blessing={}, player={}",
                    definition.id(), player.getScoreboardName());
            return false;
        }
        Item curse = definition.curseItem();
        if (curse == null)
        {
            return false;
        }

        var slot = WornPandoraSlot.find(player, stack -> stack.is(curse) && !BlessingNbt.isBlessing(stack));
        if (slot == null) return false;
        // The player may have worn Spellbound before equipping the rest of the set.
        PandoraProgress.grantPrologueIfNeeded(player);
        ItemStack blessingStack = slot.stack().copy();
        BlessingNbt.convertToBlessing(blessingStack, definition, player.getUUID());
        slot.handler().setStackInSlot(slot.index(), blessingStack);
        BlessingAdvancements.onCurseConverted(player, definition);
        PandoraProgress.onCurseConverted(player);
        if (definition == BlessingDefinitions.FREEDOM || definition == BlessingDefinitions.FEARLESSNESS)
        {
            KillReversalProgress.reset(player, definition);
            BlessingReversals.syncReversalState(player);
        }
        if (definition == BlessingDefinitions.REQUIEM)
        {
            SixthCurseProgress.markCompleted(player);
            SixthCurseProgress.reset(player);
            BlessingReversals.syncReversalState(player);
        }
        announceConversion(player, curse, definition);
        BlessingLogs.info(LOGGER, "[BlessingOfPandora] HUD conversion succeeded: blessing={}, player={}",
                definition.id(), player.getScoreboardName());
        return true;
    }

    public static boolean revertWornBlessing(
            Player player, BlessingDefinitions definition)
    {
        Item curse = definition.curseItem();
        if (curse == null)
        {
            return false;
        }

        var slot = WornPandoraSlot.find(player, stack -> stack.is(curse)
                && BlessingNbt.isBlessing(stack, definition) && BlessingOwners.isOwner(stack, player.getUUID()));
        if (slot == null) return false;
        ItemStack curseStack = slot.stack().copy();
        BlessingNbt.revertToCurse(curseStack);
        slot.handler().setStackInSlot(slot.index(), curseStack);
        PandoraProgress.onCurseReverted(player);
        announceRevert(player, curse, definition);
        BlessingLogs.info(LOGGER, "[BlessingOfPandora] HUD revert succeeded: blessing={}, player={}",
                definition.id(), player.getScoreboardName());
        return true;
    }

    private static void announceConversion(
            Player player, Item curse, BlessingDefinitions definition)
    {
        BlessingNotices.show(
                player,
                Component.translatable(
                                "blessingofpandora.message.converted",
                                new ItemStack(curse).getHoverName(),
                                Component.translatable(definition.nameKey())
                                        .withStyle(ChatFormatting.GOLD))
                        .withStyle(ChatFormatting.GOLD));
    }

    private static void announceRevert(
            Player player, Item curse, BlessingDefinitions definition)
    {
        BlessingNotices.show(
                player,
                Component.translatable(
                                "blessingofpandora.message.reverted",
                                Component.translatable(definition.nameKey())
                                        .withStyle(ChatFormatting.GOLD),
                                new ItemStack(curse).getHoverName())
                        .withStyle(ChatFormatting.GOLD));
    }
}
