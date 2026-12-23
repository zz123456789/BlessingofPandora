package com.blessingofpandora;

import dev.xkmc.pandora.content.base.IPandoraHolder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/** Seven independent sockets. The cord, not the open menu, owns their contents. */
public final class PandoraCordContents
{
    public static final int SIZE = 7;
    private static final TagKey<Item> BEADS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(BlessingOfPandora.MODID, "pandora_beads"));
    private static final String KEY = BlessingOfPandora.MODID + ":beads";
    private static final String[] SLOTS = {"0", "1", "2", "3", "4", "5", "6"};

    private PandoraCordContents() {}

    public static boolean isCord(ItemStack stack)
    {
        return stack.is(BlessingOfPandora.PANDORA_CORD.get());
    }

    public static boolean accepts(ItemStack bead)
    {
        if (bead.isEmpty() || !bead.is(BEADS) || isCord(bead)) return false;
        Item item = bead.getItem();
        if (!item.isEnabled(FeatureFlags.REGISTRY.allFlags())) return false;
        // A datapack may extend the tag, but must never turn cords into nested inventories.
        if (item instanceof IPandoraHolder || item instanceof BlockItem || item instanceof BundleItem
                || !item.canFitInsideContainerItems()) return false;
        CompoundTag tag = bead.getTag();
        if (tag != null && (tag.contains(KEY) || tag.contains("Items") || tag.contains("BlockEntityTag"))) return false;
        return !bead.getCapability(ForgeCapabilities.ITEM_HANDLER).isPresent();
    }

    private static CompoundTag entry(ItemStack cord, int index)
    {
        if (index < 0 || index >= SIZE || !isCord(cord)) return null;
        CompoundTag contents = cord.getTagElement(KEY);
        return contents != null && contents.get(SLOTS[index]) instanceof CompoundTag tag ? tag : null;
    }

    /** Detached snapshot. A removed datapack tag must not prevent retrieving an old bead. */
    public static ItemStack get(ItemStack cord, int index)
    {
        CompoundTag entry = entry(cord, index);
        // ItemStack.of can retain the input's tag by reference.
        return entry == null ? ItemStack.EMPTY : ItemStack.of(entry.copy());
    }

    public static Item itemAt(ItemStack cord, int index)
    {
        return resolveItem(entry(cord, index));
    }

    private static Item resolveItem(CompoundTag entry)
    {
        if (entry == null || entry.getByte("Count") <= 0) return Items.AIR;
        ResourceLocation id = ResourceLocation.tryParse(entry.getString("id"));
        Item item = id == null ? null : ForgeRegistries.ITEMS.getValue(id);
        return item == null ? Items.AIR : item;
    }

    // Forge stores raw NBT here. Share only the decoded snapshots, never the computed
    // enchantment level, tag membership or dynamic capability result. These reads run on
    // the server thread. Weak keys do not retain an unequipped stack or its owner.
    private record Decoded(CompoundTag source, ItemStack[] beads) {}
    private static final java.util.Map<ItemStack, Decoded> DECODED = new java.util.WeakHashMap<>();
    private static final ItemStack[] EMPTY = new ItemStack[0];

    static ItemStack[] decoded(ItemStack cord)
    {
        CompoundTag tag = cord.getTagElement(KEY);
        if (tag == null || tag.isEmpty()) return EMPTY;
        Decoded cached = DECODED.get(cord);
        if (cached != null && tag.equals(cached.source())) return cached.beads();
        ItemStack[] beads = new ItemStack[SIZE];
        for (int i = 0; i < SIZE; i++) beads[i] = get(cord, i);
        DECODED.put(cord, new Decoded(tag.copy(), beads));
        return beads;
    }

    /** Read-only, in socket order. Invalid or untagged stacks grant no effects. */
    public static Iterable<ItemStack> beads(ItemStack cord)
    {
        if (!isCord(cord) || cord.getTagElement(KEY) == null) return List.of();
        List<ItemStack> result = new ArrayList<>(SIZE);
        for (int i = 0; i < SIZE; i++)
        {
            ItemStack bead = get(cord, i);
            if (bead.getCount() == 1 && accepts(bead)) result.add(bead);
        }
        return result;
    }

    public static boolean set(ItemStack cord, int index, ItemStack bead)
    {
        if (index < 0 || index >= SIZE || !isCord(cord) || cord.getCount() != 1) return false;
        if (!bead.isEmpty() && (bead.getCount() != 1 || !accepts(bead))) return false;
        String key = SLOTS[index];
        if (bead.isEmpty())
        {
            CompoundTag contents = cord.getTagElement(KEY);
            if (contents == null) return true;
            contents.remove(key);
            if (contents.isEmpty()) cord.removeTagKey(KEY);
        }
        else
        {
            cord.getOrCreateTagElement(KEY).put(key, bead.save(new CompoundTag()));
        }
        return true;
    }

    public static int count(ItemStack cord)
    {
        if (!isCord(cord)) return 0;
        CompoundTag contents = cord.getTagElement(KEY);
        if (contents == null) return 0;
        // A saved slot can reference an item that no longer exists in this installation.
        int count = 0;
        for (int i = 0; i < SIZE; i++)
        {
            if (contents.get(SLOTS[i]) instanceof CompoundTag entry && resolveItem(entry) != Items.AIR) count++;
        }
        return count;
    }
}
