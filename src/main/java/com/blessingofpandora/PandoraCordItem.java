package com.blessingofpandora;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;
import java.util.UUID;

/** One real Pandora charm. Each occupied position has its own stable modifier identity. */
public final class PandoraCordItem extends Item implements ICurioItem
{
    private static final String TOOLTIP = "tooltip.blessingofpandora.pandora_cord.";
    private static final TextColor SILVER = TextColor.fromRgb(0xC8D8E8);

    private static java.util.function.BooleanSupplier showDetails = () -> false;

    // Only the client installs the keyboard query. A dedicated server never loads Screen.
    private static java.util.function.Supplier<Player> viewer = () -> null;

    public static void setDetailKey(java.util.function.BooleanSupplier key, java.util.function.Supplier<Player> current)
    {
        showDetails = key;
        viewer = current;
    }

    public PandoraCordItem()
    {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    }

    public static Component countLabel(int used)
    {
        return Component.translatable(TOOLTIP + "count." + used);
    }

    @Override
    public String getDescriptionId(ItemStack stack)
    {
        return PandoraCordContents.count(stack) == 0 ? getDescriptionId() : getDescriptionId() + ".strand";
    }

    @Override
    public boolean canFitInsideContainerItems() { return false; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
    {
        if (!level.isClientSide()) PandoraCordMenu.open(player, hand);
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    @Override
    public boolean canEquip(SlotContext context, ItemStack stack)
    {
        if (!"pandora_charm".equals(context.identifier())) return false;
        if (!BlessingOfPandoraConfig.cordEnabled()) return false;
        for (ItemStack bead : PandoraCordContents.beads(stack))
        {
            var curio = CuriosApi.getCurio(bead).orElse(null);
            if (curio != null && !curio.canEquip(context)) return false;
        }
        return true;
    }

    @Override
    public void curioTick(SlotContext context, ItemStack stack)
    {
        if (BlessingOfPandoraConfig.cordEnabled() && BlessingOfPandoraConfig.maxSameOrbCount() == 0
                && !context.cosmetic() && context.entity() instanceof Player player && player.isAlive() && !player.isSpectator())
            PandoraCordEffects.tick(context, stack);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(
            SlotContext context, UUID id, ItemStack cord)
    {
        Multimap<Attribute, AttributeModifier> result = LinkedHashMultimap.create();
        if (!BlessingOfPandoraConfig.cordEnabled()) return result;
        boolean limited = BlessingOfPandoraConfig.maxSameOrbCount() > 0;
        if (limited && context.entity() instanceof Player) return result;
        CordSelection preview = limited ? new CordSelection() : null;
        for (int i = 0; i < PandoraCordContents.SIZE; i++)
        {
            ItemStack bead = PandoraCordContents.get(cord, i);
            if (bead.getCount() != 1 || !PandoraCordContents.accepts(bead)) continue;
            if (preview != null && !preview.admit(bead)) continue;
            var curio = CuriosApi.getCurio(bead).orElse(null);
            if (curio == null) continue;
            UUID key = new UUID(id.getMostSignificantBits() ^ 0x49f887a4b9104d26L,
                    id.getLeastSignificantBits() ^ (0xb8a37b8e0a9a1180L + i));
            result.putAll(curio.getAttributeModifiers(context, key));
        }
        return result;
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer)
    {
        consumer.accept(com.blessingofpandora.client.PandoraCordRenderer.EXTENSION);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag)
    {
        appendCordTooltip(stack, tooltip, showDetails.getAsBoolean());
    }

    static void appendCordTooltip(ItemStack stack, List<Component> tooltip, boolean details)
    {
        boolean enabled = BlessingOfPandoraConfig.cordEnabled();
        int used = PandoraCordContents.count(stack);
        if (!details)
        {
            tooltip.add(Component.translatable(TOOLTIP + "title").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            for (int i = 1; i <= 4; i++)
                tooltip.add(Component.translatable(TOOLTIP + "line" + i).withStyle(style -> style.withColor(SILVER)));
        }
        tooltip.add(Component.literal("✦ ── ").append(countLabel(used)).append(" ── ✦").withStyle(ChatFormatting.GOLD));
        if (!enabled) tooltip.add(Component.translatable(TOOLTIP + "disabled").withStyle(ChatFormatting.RED));
        if (!details)
        {
            if (enabled)
            {
                tooltip.add(Component.translatable(TOOLTIP + "open").withStyle(ChatFormatting.GRAY));
                tooltip.add(Component.translatable(TOOLTIP + "wear").withStyle(ChatFormatting.DARK_AQUA));
            }
            tooltip.add(Component.translatable(TOOLTIP + "shift").withStyle(ChatFormatting.YELLOW));
            return;
        }

        CordSelection preview = CordSelection.preview(viewer.get(), stack);
        if (used > 0) tooltip.add(Component.translatable(TOOLTIP + "details").withStyle(ChatFormatting.AQUA));
        int limit = BlessingOfPandoraConfig.maxSameOrbCount();
        if (enabled && limit > 0)
            tooltip.add(Component.translatable(TOOLTIP + "cap", limit).withStyle(ChatFormatting.GRAY));
        for (int i = 0; i < PandoraCordContents.SIZE; i++)
        {
            var bead = PandoraCordContents.get(stack, i);
            if (bead.isEmpty()) continue;
            boolean valid = bead.getCount() == 1 && PandoraCordContents.accepts(bead);
            boolean admitted = valid && preview.admit(bead);
            var line = Component.literal(" ◆ ").append(bead.getHoverName().copy());
            line.withStyle(enabled && admitted ? ChatFormatting.AQUA : ChatFormatting.GRAY);
            if (enabled && !admitted)
                line.append(Component.literal("  ").append(Component.translatable(
                        TOOLTIP + (valid ? "limited" : "invalid"))).withStyle(ChatFormatting.RED));
            tooltip.add(line);
        }
        if (used < PandoraCordContents.SIZE)
            tooltip.add(Component.literal(" ◇ ").append(Component.translatable(
                    TOOLTIP + "empty." + (PandoraCordContents.SIZE - used))).withStyle(ChatFormatting.GRAY));
    }
}
