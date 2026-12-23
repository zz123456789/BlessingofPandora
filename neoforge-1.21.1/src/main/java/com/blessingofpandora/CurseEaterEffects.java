package com.blessingofpandora;

import dev.xkmc.pandora.content.base.PandoraItemHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;

/** Transfers only physically stored curses. Item-provided enchantments cannot be consumed. */
public final class CurseEaterEffects
{
    private CurseEaterEffects() {}

    public static void apply(ServerPlayer player)
    {
        Item seventh = BlessingDefinitions.LIBERATION.curseItem();
        if (seventh == null || !player.isAlive() || player.isSpectator()) return;
        ItemStack main = player.getMainHandItem();
        ItemStack off = BlessingOfPandoraConfig.curseEaterOffhand() ? player.getOffhandItem() : ItemStack.EMPTY;
        var mainCurses = storedCurses(main, seventh);
        var offCurses = storedCurses(off, seventh);
        if (mainCurses.isEmpty() && offCurses.isEmpty()) return;

        if (EquippedPandora.find(player, PandoraCordEffects::isEaterOrStrand).isEmpty()) return;
        ItemStack worn = BlessingReversals.findWornCurseStack(player, seventh);
        if (worn.isEmpty() && BlessingOfPandoraConfig.curseEaterTransferOnly()) return;
        if (!worn.isEmpty() && !transfer(player, worn, mainCurses, offCurses)) return;

        boolean cleanedMain = cleanse(player, InteractionHand.MAIN_HAND, main, mainCurses);
        boolean cleanedOff = cleanse(player, InteractionHand.OFF_HAND, off, offCurses);
        if (!cleanedMain && !cleanedOff) return;
        player.getInventory().setChanged();
        if (player.connection != null && BlessingOfPandoraConfig.showOrbNotifications())
        {
            var consumed = new LinkedHashSet<Holder<Enchantment>>();
            if (cleanedMain) consumed.addAll(mainCurses.keySet());
            if (cleanedOff) consumed.addAll(offCurses.keySet());
            player.displayClientMessage(notice(!worn.isEmpty(), consumed), true);
        }
    }

    // One short action-bar message for both hands. Let the client translate each name.
    private static Component notice(boolean transferred, LinkedHashSet<Holder<Enchantment>> consumed)
    {
        String prefix = "actionbar.blessingofpandora.curse_eater_orb.";
        var names = Component.empty().withStyle(ChatFormatting.LIGHT_PURPLE);
        int shown = 0;
        for (var curse : consumed)
        {
            if (shown == 2) break;
            Component name = curse.value().description();
            if (shown++ != 0) names.append(Component.translatable(prefix + "separator"));
            names.append(name);
        }
        Component more = consumed.size() > shown
                ? Component.translatable(prefix + "more", consumed.size()) : Component.empty();
        return Component.translatable(prefix + (transferred ? "transfer" : "cleanse"), names, more)
                .withStyle(ChatFormatting.GOLD);
    }

    private static Map<Holder<Enchantment>, Integer> storedCurses(ItemStack stack, Item seventh)
    {
        // Never eat the enchantments a player is preparing on Spellbound itself.
        if (stack.isEmpty() || stack.is(seventh)) return Map.of();
        if (stack.is(Items.ENCHANTED_BOOK) && !BlessingOfPandoraConfig.curseEaterBooks()) return Map.of();
        var result = collect(stack.get(DataComponents.ENCHANTMENTS), null);
        result = collect(stack.get(DataComponents.STORED_ENCHANTMENTS), result);
        return result == null ? Map.of() : result;
    }

    private static Map<Holder<Enchantment>, Integer> collect(ItemEnchantments entries,
                                                            Map<Holder<Enchantment>, Integer> result)
    {
        if (entries == null || entries.isEmpty()) return result;
        for (var entry : entries.entrySet())
        {
            if (entry.getIntValue() <= 0 || !entry.getKey().is(EnchantmentTags.CURSE)) continue;
            var key = entry.getKey().unwrapKey().orElse(null);
            if (key == null || BlessingOfPandoraConfig.isCurseEaterExcluded(key.location())) continue;
            if (result == null) result = new LinkedHashMap<>();
            result.merge(entry.getKey(), entry.getIntValue(), Math::max);
        }
        return result;
    }

    private static boolean transfer(ServerPlayer player, ItemStack worn, Map<Holder<Enchantment>, Integer> main,
                                    Map<Holder<Enchantment>, Integer> off)
    {
        var original = worn.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        var curses = new ItemEnchantments.Mutable(original);
        main.forEach(curses::upgrade);
        off.forEach(curses::upgrade);
        var result = curses.toImmutable();
        // Holder contents are immutable components. Verify the actual equipped copy before draining either hand.
        boolean changed = !original.equals(result);
        ItemStack target = changed ? worn.copy() : worn;
        if (changed) target.set(DataComponents.ENCHANTMENTS, result);
        boolean[] accepted = {false};
        EquippedPandora.visitMutable(player, (handler, index, current) -> {
            if (!ItemStack.matches(current, worn)) return false;
            // Stop at this slot even if a reload invalidated it. Never fall through to another copy.
            if (handler instanceof PandoraItemHandler holder && !holder.isItemValid(index, target)) return true;
            if (changed) handler.setStackInSlot(index, target);
            accepted[0] = true;
            return true;
        });
        return accepted[0] && (!changed || ItemStack.matches(BlessingReversals.findWornCurseStack(player, worn.getItem()), target));
    }

    private static boolean cleanse(ServerPlayer player, InteractionHand hand, ItemStack stack,
                                   Map<Holder<Enchantment>, Integer> selected)
    {
        if (selected.isEmpty() || player.getItemInHand(hand) != stack) return false;
        boolean changed = removeSelected(stack, DataComponents.ENCHANTMENTS, selected);
        changed |= removeSelected(stack, DataComponents.STORED_ENCHANTMENTS, selected);
        if (!changed) return false;
        if (stack.is(Items.ENCHANTED_BOOK)
                && stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty()
                && stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty())
        {
            ItemStack book = stack.transmuteCopy(Items.BOOK);
            book.remove(DataComponents.STORED_ENCHANTMENTS);
            player.setItemInHand(hand, book);
        }
        return true;
    }

    private static boolean removeSelected(ItemStack stack, DataComponentType<ItemEnchantments> type,
                                          Map<Holder<Enchantment>, Integer> selected)
    {
        var original = stack.get(type);
        if (original == null || original.isEmpty()) return false;
        var result = new ItemEnchantments.Mutable(original);
        result.removeIf(selected::containsKey);
        var updated = result.toImmutable();
        if (updated.equals(original)) return false;
        stack.set(type, updated);
        return true;
    }
}
