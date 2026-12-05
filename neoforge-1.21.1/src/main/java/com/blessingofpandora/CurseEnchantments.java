package com.blessingofpandora;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import java.util.HashSet;
import java.util.Set;

public final class CurseEnchantments {
    private CurseEnchantments() {}

    public static void removeStoredCurses(ItemStack stack) {
        removeCurses(stack, DataComponents.ENCHANTMENTS);
        removeCurses(stack, DataComponents.STORED_ENCHANTMENTS);
    }

    private static void removeCurses(ItemStack stack, DataComponentType<ItemEnchantments> type) {
        ItemEnchantments original = stack.get(type);
        if (original == null || original.isEmpty()) return;
        ItemEnchantments.Mutable result = new ItemEnchantments.Mutable(original);
        result.removeIf(holder -> holder.is(EnchantmentTags.CURSE));
        ItemEnchantments updated = result.toImmutable();
        if (!updated.equals(original)) stack.set(type, updated);
    }

    public static long count(ItemStack stack) { return count(stack, null); }

    public static long count(ItemStack stack, HolderLookup.Provider registries) {
        if (stack.isEmpty()) return 0;
        Set<Holder<Enchantment>> curses = new HashSet<>();
        if (registries != null) collect(stack.getAllEnchantments(registries.lookupOrThrow(Registries.ENCHANTMENT)), curses);
        collect(stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY), curses);
        collect(stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY), curses);
        return curses.size();
    }

    private static void collect(ItemEnchantments enchantments, Set<Holder<Enchantment>> curses) {
        for (var entry : enchantments.entrySet()) {
            if (entry.getIntValue() > 0 && entry.getKey().is(EnchantmentTags.CURSE)) curses.add(entry.getKey());
        }
    }
}
