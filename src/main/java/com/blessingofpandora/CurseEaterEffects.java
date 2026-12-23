package com.blessingofpandora;

import dev.xkmc.pandora.content.base.BasePandoraInvWrapper;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;

/** Transfers only physically stored curses. Item-provided enchantments cannot be consumed. */
public final class CurseEaterEffects
{
    private static final String[] KEYS = {"Enchantments", "StoredEnchantments"};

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

        // A projected Pandora slot may still tick briefly after the holder has moved.
        if (WornPandoraSlot.find(player, PandoraCordEffects::isEaterOrStrand) == null) return;
        var slot = WornPandoraSlot.find(player, stack -> stack.is(seventh) && !BlessingNbt.isBlessing(stack));
        if (slot == null && BlessingOfPandoraConfig.curseEaterTransferOnly()) return;
        if (slot != null && !transfer(slot, mainCurses, offCurses)) return;

        boolean cleanedMain = cleanse(player, InteractionHand.MAIN_HAND, main, mainCurses);
        boolean cleanedOff = cleanse(player, InteractionHand.OFF_HAND, off, offCurses);
        if (!cleanedMain && !cleanedOff) return;
        player.getInventory().setChanged();
        if (player.connection != null && BlessingOfPandoraConfig.showOrbNotifications())
        {
            var consumed = new LinkedHashSet<ResourceLocation>();
            if (cleanedMain) consumed.addAll(mainCurses.keySet());
            if (cleanedOff) consumed.addAll(offCurses.keySet());
            player.displayClientMessage(notice(slot != null, consumed), true);
        }
    }

    // One short action-bar message for both hands. Let the client translate each name.
    private static Component notice(boolean transferred, LinkedHashSet<ResourceLocation> consumed)
    {
        String prefix = "actionbar.blessingofpandora.curse_eater_orb.";
        var names = Component.empty().withStyle(ChatFormatting.LIGHT_PURPLE);
        int shown = 0;
        for (var curse : consumed)
        {
            if (shown == 2) break;
            var enchantment = ForgeRegistries.ENCHANTMENTS.getValue(curse);
            Component name = enchantment == null ? Component.literal(curse.toString())
                    : Component.translatable(enchantment.getDescriptionId());
            if (shown++ != 0) names.append(Component.translatable(prefix + "separator"));
            names.append(name);
        }
        Component more = consumed.size() > shown
                ? Component.translatable(prefix + "more", consumed.size()) : Component.empty();
        return Component.translatable(prefix + (transferred ? "transfer" : "cleanse"), names, more)
                .withStyle(ChatFormatting.GOLD);
    }

    private static Map<ResourceLocation, Integer> storedCurses(ItemStack stack, Item seventh)
    {
        // Never eat the enchantments a player is preparing on Spellbound itself.
        CompoundTag tag = stack.getTag();
        if (tag == null || stack.isEmpty() || stack.is(seventh)) return Map.of();
        if (stack.is(Items.ENCHANTED_BOOK) && !BlessingOfPandoraConfig.curseEaterBooks()) return Map.of();
        Map<ResourceLocation, Integer> result = null;
        for (String key : KEYS)
        {
            if (!tag.contains(key, Tag.TAG_LIST)) continue;
            ListTag entries = tag.getList(key, Tag.TAG_COMPOUND);
            for (int i = 0; i < entries.size(); i++)
            {
                CompoundTag entry = entries.getCompound(i);
                int level = EnchantmentHelper.getEnchantmentLevel(entry);
                if (level <= 0) continue;
                ResourceLocation id = EnchantmentHelper.getEnchantmentId(entry);
                var enchantment = id == null ? null : ForgeRegistries.ENCHANTMENTS.getValue(id);
                if (enchantment == null || !enchantment.isCurse() || BlessingOfPandoraConfig.isCurseEaterExcluded(id)) continue;
                if (result == null) result = new LinkedHashMap<>();
                result.merge(id, level, Math::max);
            }
        }
        return result == null ? Map.of() : result;
    }

    private static boolean transfer(WornPandoraSlot slot, Map<ResourceLocation, Integer> main,
                                    Map<ResourceLocation, Integer> off)
    {
        ItemStack target = slot.stack().copy();
        CompoundTag tag = target.getOrCreateTag();
        ListTag entries = tag.getList("Enchantments", Tag.TAG_COMPOUND);
        // Never overwrite an unreadable list. Keep unknown entries and auxiliary NBT intact.
        if (tag.contains("Enchantments") && tag.get("Enchantments") != entries) return false;
        var incoming = new HashMap<>(main);
        off.forEach((id, level) -> incoming.merge(id, level, Math::max));
        for (int i = 0; i < entries.size(); i++)
        {
            CompoundTag entry = entries.getCompound(i);
            Integer level = incoming.remove(EnchantmentHelper.getEnchantmentId(entry));
            if (level != null && level > entry.getInt("lvl")) entry.putShort("lvl", level.shortValue());
        }
        incoming.forEach((id, level) -> entries.add(EnchantmentHelper.storeEnchantment(id, level)));
        tag.put("Enchantments", entries);
        // A reload can invalidate an occupied socket. Pandora throws on invalid writes.
        if (slot.handler() instanceof BasePandoraInvWrapper holder && !holder.isItemValid(slot.index(), target))
            return false;
        if (ItemStack.matches(slot.stack(), target)) return true;
        slot.handler().setStackInSlot(slot.index(), target);
        return ItemStack.matches(slot.handler().getStackInSlot(slot.index()), target);
    }

    private static boolean cleanse(ServerPlayer player, InteractionHand hand, ItemStack stack,
                                   Map<ResourceLocation, Integer> selected)
    {
        if (selected.isEmpty() || player.getItemInHand(hand) != stack) return false;
        CompoundTag tag = stack.getTag();
        if (tag == null) return false;
        boolean changed = false;
        for (String key : KEYS)
        {
            if (!tag.contains(key, Tag.TAG_LIST)) continue;
            ListTag entries = tag.getList(key, Tag.TAG_COMPOUND);
            if (entries.isEmpty()) continue;
            for (int i = entries.size() - 1; i >= 0; i--)
            {
                CompoundTag entry = entries.getCompound(i);
                if (EnchantmentHelper.getEnchantmentLevel(entry) <= 0
                        || !selected.containsKey(EnchantmentHelper.getEnchantmentId(entry))) continue;
                entries.remove(i);
                changed = true;
            }
            if (entries.isEmpty()) tag.remove(key);
        }
        if (!changed) return false;
        if (tag.isEmpty()) stack.setTag(null);
        if (stack.is(Items.ENCHANTED_BOOK) && !tag.contains("StoredEnchantments") && !tag.contains("Enchantments"))
        {
            CompoundTag book = stack.save(new CompoundTag());
            book.putString("id", "minecraft:book");
            player.setItemInHand(hand, ItemStack.of(book));
        }
        return true;
    }
}
