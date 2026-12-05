package com.blessingofpandora;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import top.theillusivec4.curios.api.CuriosApi;

/** Active equipment only, with a saturation limit that also prevents integer overflow. */
public final class BlessingEnchantmentLevels
{
    public static final int MAX_USEFUL_LEVELS = 400;

    private BlessingEnchantmentLevels() {}

    public static int total(LivingEntity wearer)
    {
        int levels = com.blessingofpandora.compat.love.LoveSharing.enchantmentLevels(wearer);
        if (levels >= MAX_USEFUL_LEVELS) return MAX_USEFUL_LEVELS;
        for (ItemStack stack : wearer.getAllSlots())
        {
            levels += count(stack, MAX_USEFUL_LEVELS - levels, wearer.registryAccess());
            if (levels == MAX_USEFUL_LEVELS) return levels;
        }
        int[] total = {levels};
        EquippedPandora.forEach(wearer, stack ->
                total[0] += count(stack, MAX_USEFUL_LEVELS - total[0], wearer.registryAccess()));
        return total[0];
    }

    private static int count(ItemStack stack, int remaining, HolderLookup.Provider registries)
    {
        if (stack.isEmpty() || remaining <= 0) return 0;
        int count = 0;
        // Forge's map includes active item-provided enchantments and deduplicates each enchantment.
        // Do not re-add raw NBT: disabled enchantments and the fake blessing glint must not count.
        for (var entry : stack.getAllEnchantments(registries.lookupOrThrow(Registries.ENCHANTMENT)).entrySet())
        {
            if (entry.getIntValue() <= 0) continue;
            count += Math.min(entry.getIntValue(), remaining - count);
            if (count == remaining) break;
        }
        return count;
    }
}
