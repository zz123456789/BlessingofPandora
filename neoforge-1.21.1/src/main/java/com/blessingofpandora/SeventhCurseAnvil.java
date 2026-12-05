package com.blessingofpandora;

import net.minecraft.network.chat.Component;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** The seventh curse accepts every curse book, independent of equipment categories. */
@EventBusSubscriber(modid = BlessingOfPandora.MODID)
public final class SeventhCurseAnvil
{
    private SeventhCurseAnvil() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAnvilUpdate(AnvilUpdateEvent event)
    {
        ItemStack left = event.getLeft();
        if (left.isEmpty() || BlessingNbt.isBlessing(left)
                || BlessingDefinitions.LIBERATION.curseItem() == null
                || !left.is(BlessingDefinitions.LIBERATION.curseItem())
                || !event.getRight().is(Items.ENCHANTED_BOOK)) return;

        var enchantments = new ItemEnchantments.Mutable(EnchantmentHelper.getEnchantmentsForCrafting(left));
        boolean changed = false;
        for (var entry : EnchantmentHelper.getEnchantmentsForCrafting(event.getRight()).entrySet())
        {
            var enchantment = entry.getKey();
            int incoming = entry.getIntValue();
            if (enchantment == null || !enchantment.is(EnchantmentTags.CURSE) || incoming <= 0) continue;
            int old = enchantments.getLevel(enchantment);
            int level = Math.min(enchantment.value().getMaxLevel(), old == incoming ? incoming + 1 : Math.max(old, incoming));
            if (level > old)
            {
                enchantments.set(enchantment, level);
                changed = true;
            }
        }
        if (!changed) return;
        ItemStack output = left.copy();
        EnchantmentHelper.setEnchantments(output, enchantments.toImmutable());
        String name = event.getName();
        if (name != null)
        {
            if (name.isBlank()) output.remove(DataComponents.CUSTOM_NAME);
            else output.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        }
        event.setOutput(output);
        event.setCost(1);
        event.setMaterialCost(1);
    }
}
