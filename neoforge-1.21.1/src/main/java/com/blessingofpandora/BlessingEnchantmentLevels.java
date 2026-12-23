package com.blessingofpandora;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;

/** Active equipment only, with a saturation limit that also prevents integer overflow. */
public final class BlessingEnchantmentLevels
{
    public static final int MAX_USEFUL_LEVELS = 400;

    private static final int KINDS = BlessingDefinitions.values().length;
    private final int[] best = new int[KINDS];
    private int total;
    private CordSelection selection;

    private final HolderLookup.RegistryLookup<net.minecraft.world.item.enchantment.Enchantment> enchantments;

    private BlessingEnchantmentLevels(LivingEntity wearer)
    {
        enchantments = wearer.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
    }

    public static int total(LivingEntity wearer)
    {
        return total(wearer, null);
    }

    static int total(LivingEntity wearer, java.util.List<ItemStack> equipment)
    {
        BlessingEnchantmentLevels levels = new BlessingEnchantmentLevels(wearer);
        for (ItemStack stack : wearer.getAllSlots())
        {
            levels.add(wearer, stack);
            if (levels.total == MAX_USEFUL_LEVELS) return levels.total;
        }
        if (equipment != null)
        {
            for (ItemStack stack : equipment)
            {
                levels.addCurio(wearer, stack);
                if (levels.total == MAX_USEFUL_LEVELS) break;
            }
            return levels.total;
        }
        EquippedPandora.forEach(wearer, stack -> levels.addCurio(wearer, stack));
        return levels.total;
    }

    // Only a worn cord exposes its beads. A held cord contributes its own enchantments only.
    private void addCurio(LivingEntity wearer, ItemStack stack)
    {
        add(wearer, stack);
        if (total == MAX_USEFUL_LEVELS || !PandoraCordContents.isCord(stack)
                || !BlessingOfPandoraConfig.cordEnabled()) return;
        if (selection == null) selection = new CordSelection();
        for (ItemStack bead : PandoraCordContents.beads(stack))
        {
            if (selection.admit(bead)) add(wearer, bead);
            if (total == MAX_USEFUL_LEVELS) return;
        }
    }

    private void add(LivingEntity wearer, ItemStack stack)
    {
        if (stack.isEmpty() || total == MAX_USEFUL_LEVELS) return;
        if (!BlessingNbt.isBlessing(stack))
        {
            total += count(stack, MAX_USEFUL_LEVELS - total);
            return;
        }
        BlessingDefinitions definition = BlessingNbt.getUsableBlessing(stack, wearer);
        if (definition == null) return;
        // Replace the previous contribution, so slot order cannot change protection.
        int index = definition.ordinal();
        int previous = best[index];
        int current = count(stack, MAX_USEFUL_LEVELS - total + previous);
        if (current > previous)
        {
            best[index] = current;
            total += current - previous;
        }
    }

    private int count(ItemStack stack, int remaining)
    {
        int count = 0;
        // Forge's map includes active item-provided enchantments and deduplicates each enchantment.
        // Do not re-add raw NBT: disabled enchantments and the fake blessing glint must not count.
        for (var entry : stack.getAllEnchantments(enchantments).entrySet())
        {
            if (entry.getIntValue() <= 0) continue;
            count += Math.min(entry.getIntValue(), remaining - count);
            if (count == remaining) break;
        }
        return count;
    }
}
