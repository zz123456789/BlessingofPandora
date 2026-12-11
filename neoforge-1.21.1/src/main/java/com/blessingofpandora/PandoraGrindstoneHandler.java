package com.blessingofpandora;

import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.event.GrindstoneEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = BlessingOfPandora.MODID)
public final class PandoraGrindstoneHandler
{
    private PandoraGrindstoneHandler()
    {
    }

    @SubscribeEvent
    public static void onPlaceItem(GrindstoneEvent.OnPlaceItem event)
    {
        int equipmentSlot = equipmentSlot(event.getTopItem(), event.getBottomItem());
        if (equipmentSlot < 0)
        {
            return;
        }
        event.setOutput(EnchantedBookItem.createForEnchantment(
                new EnchantmentInstance(PandoraCurseEnchantment.stored(equipmentSlot == 0 ? event.getTopItem() : event.getBottomItem()), 1)));
        // This recipe transfers the curse; it does not also award disenchanting XP.
        event.setXp(0);
    }

    @SubscribeEvent
    public static void onTakeItem(GrindstoneEvent.OnTakeItem event)
    {
        int equipmentSlot = equipmentSlot(event.getTopItem(), event.getBottomItem());
        if (equipmentSlot < 0)
        {
            return;
        }
        ItemStack equipment = (equipmentSlot == 0
                ? event.getTopItem() : event.getBottomItem()).copy();
        ItemStack books = (equipmentSlot == 0
                ? event.getBottomItem() : event.getTopItem()).copy();
        // In 1.21 the empty enchantments component still marks gear as able to receive enchantments.
        clearEnchantments(equipment, DataComponents.ENCHANTMENTS);
        clearEnchantments(equipment, DataComponents.STORED_ENCHANTMENTS);
        equipment.set(DataComponents.REPAIR_COST, 0);
        books.shrink(1);
        event.setNewTopItem(equipmentSlot == 0 ? equipment : books);
        event.setNewBottomItem(equipmentSlot == 0 ? books : equipment);
        event.setXp(0);
    }

    private static void clearEnchantments(ItemStack equipment, DataComponentType<ItemEnchantments> type)
    {
        ItemEnchantments original = equipment.get(type);
        if (original == null || original.isEmpty()) return;
        ItemEnchantments.Mutable cleared = new ItemEnchantments.Mutable(original);
        cleared.removeIf(enchantment -> true);
        equipment.set(type, cleared.toImmutable());
    }

    private static int equipmentSlot(ItemStack top, ItemStack bottom)
    {
        if (bottom.is(Items.BOOK) && isCursedEquipment(top))
        {
            return 0;
        }
        if (top.is(Items.BOOK) && isCursedEquipment(bottom))
        {
            return 1;
        }
        return -1;
    }

    private static boolean isCursedEquipment(ItemStack stack)
    {
        // Only extract a physically stored curse, so an item's permanent/dynamic
        // enchantment cannot be used to produce an unlimited supply of books.
        return !stack.isEmpty() && stack.getCount() == 1
                && !stack.is(Items.BOOK) && !stack.is(Items.ENCHANTED_BOOK)
                && PandoraCurseHandler.storedEnchantmentLevel(stack) > 0;
    }
}
