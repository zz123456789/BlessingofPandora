package com.blessingofpandora;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;

public final class CurseEaterOrbItem extends Item implements ICurioItem
{
    private static final int INTERVAL = 5;
    private static final String TOOLTIP = "tooltip.blessingofpandora.curse_eater_orb.";

    public CurseEaterOrbItem()
    {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    }

    @Override
    public boolean canEquip(SlotContext context, ItemStack stack)
    {
        return "pandora_charm".equals(context.identifier());
    }

    static boolean due(SlotContext context)
    {
        return !context.cosmetic() && context.entity() instanceof ServerPlayer player
                && player.isAlive() && !player.isSpectator()
                && (player.tickCount + player.getId()) % INTERVAL == 0;
    }

    @Override
    public void curioTick(SlotContext context, ItemStack stack)
    {
        // Pandora may forward the holder's context. Check physical slots before changing a hand.
        if (due(context)) CurseEaterEffects.apply((ServerPlayer) context.entity());
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag)
    {
        appendOrbTooltip(tooltip);
    }

    static void appendOrbTooltip(List<Component> tooltip)
    {
        boolean offhand = BlessingOfPandoraConfig.curseEaterOffhand();
        boolean only = BlessingOfPandoraConfig.curseEaterTransferOnly();
        String first = only
                ? (offhand ? TOOLTIP + "only" : TOOLTIP + "only_main")
                : (offhand ? TOOLTIP + "cleanse" : TOOLTIP + "cleanse_main");
        tooltip.add(Component.translatable(first).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(only ? TOOLTIP + "require_seventh" : TOOLTIP + "transfer")
                .withStyle(ChatFormatting.DARK_AQUA));
        if (!BlessingOfPandoraConfig.curseEaterBooks())
            tooltip.add(Component.translatable(TOOLTIP + "skip_books").withStyle(ChatFormatting.YELLOW));
    }
}
