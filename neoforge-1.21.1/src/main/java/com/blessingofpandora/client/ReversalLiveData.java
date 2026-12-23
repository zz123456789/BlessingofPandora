package com.blessingofpandora.client;

import com.blessingofpandora.BlessingDefinitions;
import com.blessingofpandora.BlessingNbt;
import com.blessingofpandora.CurseEnchantments;
import com.blessingofpandora.ReversalSettings;
import com.blessingofpandora.SeventhCursePreview;
import com.blessingofpandora.ReversalDescriptions;
import com.blessingofpandora.SixthCurseProgress;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class ReversalLiveData
{
    public static final int NOT_WORN = 0;
    public static final int WEARING_CURSE = 1;
    public static final int WEARING_BLESSING = 2;

    private ReversalLiveData()
    {
    }

    public static int wornState(BlessingDefinitions definition)
    {
        Player player = Minecraft.getInstance().player;
        if (player == null)
        {
            return NOT_WORN;
        }
        Item curse = definition.curseItem();
        ItemStack stack = findWornItem(player, curse);
        if (stack.isEmpty())
        {
            return NOT_WORN;
        }
        return BlessingNbt.isBlessing(stack, definition)
                ? WEARING_BLESSING
                : WEARING_CURSE;
    }

    public static Component liveLiberationStep()
    {
        return liveLiberationStep(null);
    }

    public static Component liveLiberationStep(InteractionHand inspectedHand)
    {
        Player player = Minecraft.getInstance().player;
        long curseCount = player == null ? 0L : inspectedHand == null
                ? CurseEnchantments.count(findWornItem(player, BlessingDefinitions.LIBERATION.curseItem(), true), player.registryAccess())
                : SeventhCursePreview.count(player, inspectedHand);
        return liveLiberationStep(curseCount, inspectedHand != null);
    }

    static Component liveLiberationStep(long curseCount, boolean heldPreview)
    {
        return ReversalDescriptions.liveLiberationStep(curseCount, ReversalSettings.display(), heldPreview);
    }

    // Read the worn form and its XP from the same server update, even while a
    // necklace move is still being applied to the client inventory.
    private static int requiemWornState()
    {
        return switch (ClientReversalPermission.sixthCurseState())
        {
            case SixthCurseProgress.WEARING_CURSE -> WEARING_CURSE;
            case SixthCurseProgress.WEARING_COMPLETED_BLESSING,
                    SixthCurseProgress.WEARING_BLESSING -> WEARING_BLESSING;
            default -> NOT_WORN;
        };
    }

    /** Optional extra progress, separate from the worn item shared by every row. */
    public static Component liveProgressStep(BlessingDefinitions definition, InteractionHand inspectedHand)
    {
        if (definition == BlessingDefinitions.LIBERATION)
        {
            return liveLiberationStep(inspectedHand);
        }
        if (definition == BlessingDefinitions.REQUIEM)
        {
            long absorbed = ClientReversalPermission.sixthAbsorbedExperience();
            if (absorbed > 0 || requiemWornState() != NOT_WORN)
                return ReversalDescriptions.liveRequiemStep(absorbed);
        }
        return null;
    }

    public static Component liveStateStep(BlessingDefinitions definition)
    {
        Player player = Minecraft.getInstance().player;
        if (player == null)
        {
            return Component.empty();
        }

        int state = definition == BlessingDefinitions.REQUIEM ? requiemWornState() : wornState(definition);
        Item curse = definition.curseItem();
        if (curse == null)
        {
            return Component.empty();
        }

        if (state == WEARING_CURSE)
        {
            return Component.translatable(
                            "blessingofpandora.hud.state.wearing_curse",
                            new ItemStack(curse).getHoverName())
                    .withStyle(ChatFormatting.GREEN, ChatFormatting.ITALIC);
        }
        if (state == WEARING_BLESSING)
        {
            return Component.translatable(
                            "blessingofpandora.hud.state.wearing_blessing",
                            Component.translatable(definition.nameKey()))
                    .withStyle(ChatFormatting.GREEN, ChatFormatting.ITALIC);
        }
        return Component.translatable(
                        "blessingofpandora.hud.state.not_worn",
                        new ItemStack(curse).getHoverName())
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
    }

    static Component condition(BlessingDefinitions definition, InteractionHand inspectedHand)
    {
        Component base = ReversalDescriptions.condition(definition, liveProgressStep(definition, inspectedHand));
        Component state = liveStateStep(definition);
        if (state.getString().isEmpty())
        {
            return base;
        }
        return base.copy().append(" ").append(state);
    }

    static ItemStack findWornItem(Player player, Item item)
    {
        return findWornItem(player, item, false);
    }

    private static ItemStack findWornItem(Player player, Item item, boolean curseOnly)
    {
        if (player == null || item == null) return ItemStack.EMPTY;
        // 1.21 Pandora exposes its contained charms as item components rather than virtual Curios slots.
        return com.blessingofpandora.EquippedPandora.find(player, stack -> matches(stack, item, curseOnly));
    }

    private static boolean matches(ItemStack stack, Item item, boolean curseOnly)
    {
        return stack.is(item) && (!curseOnly || !BlessingNbt.isBlessing(stack));
    }

}
