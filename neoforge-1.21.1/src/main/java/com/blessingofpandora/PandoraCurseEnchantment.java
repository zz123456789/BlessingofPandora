package com.blessingofpandora;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** The enchantment definition is loaded from data; holders remain registry-context specific. */
public final class PandoraCurseEnchantment {
    private PandoraCurseEnchantment() {}

    public static Holder<Enchantment> resolve(HolderLookup.Provider registries) {
        return registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(BlessingOfPandora.PANDORA_CURSE);
    }

    public static Holder<Enchantment> stored(ItemStack stack) {
        for (var entry : stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet()) {
            if (entry.getIntValue() > 0 && entry.getKey().is(BlessingOfPandora.PANDORA_CURSE)) return entry.getKey();
        }
        return null;
    }
}
