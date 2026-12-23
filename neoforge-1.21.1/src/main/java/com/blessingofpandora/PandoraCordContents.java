package com.blessingofpandora;

import com.google.common.collect.Iterables;
import dev.xkmc.pandora.content.base.IPandoraHolder;
import dev.xkmc.pandora.init.registrate.PandoraItems;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.capabilities.Capabilities;

import java.util.List;

/** Seven independent sockets. The cord, not the open menu, owns their contents. */
public final class PandoraCordContents
{
    public static final int SIZE = 7;
    private static final TagKey<Item> BEADS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(BlessingOfPandora.MODID, "pandora_beads"));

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
                || !bead.canFitInsideContainerItems()) return false;
        return !bead.has(DataComponents.CONTAINER) && !bead.has(DataComponents.BUNDLE_CONTENTS)
                && !bead.has(DataComponents.BLOCK_ENTITY_DATA) && !bead.has(PandoraItems.DC_ITEMS.get())
                && bead.getCapability(Capabilities.ItemHandler.ITEM) == null;
    }

    /** Detached snapshot. A removed datapack tag must not prevent retrieving an old bead. */
    public static ItemStack get(ItemStack cord, int index)
    {
        if (index < 0 || index >= SIZE || !isCord(cord)) return ItemStack.EMPTY;
        var contents = cord.get(DataComponents.CONTAINER);
        return contents != null && index < contents.getSlots() ? contents.getStackInSlot(index) : ItemStack.EMPTY;
    }

    public static Item itemAt(ItemStack cord, int index)
    {
        return get(cord, index).getItem();
    }

    /** Read-only raw slots. Validate each stack before granting any effect. */
    static Iterable<ItemStack> decoded(ItemStack cord)
    {
        if (!isCord(cord)) return List.of();
        var contents = cord.get(DataComponents.CONTAINER);
        if (contents == null || contents.getSlots() > SIZE) return List.of();
        return contents.nonEmptyItems();
    }

    public static Iterable<ItemStack> beads(ItemStack cord)
    {
        return Iterables.filter(decoded(cord), bead -> bead.getCount() == 1 && accepts(bead));
    }

    public static boolean set(ItemStack cord, int index, ItemStack bead)
    {
        if (index < 0 || index >= SIZE || !isCord(cord) || cord.getCount() != 1) return false;
        if (!bead.isEmpty() && (bead.getCount() != 1 || !accepts(bead))) return false;
        var contents = cord.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        var slots = NonNullList.withSize(Math.max(SIZE, contents.getSlots()), ItemStack.EMPTY);
        contents.copyInto(slots);
        slots.set(index, bead);
        var updated = ItemContainerContents.fromItems(slots);
        if (updated.getSlots() == 0) cord.remove(DataComponents.CONTAINER);
        else cord.set(DataComponents.CONTAINER, updated);
        return true;
    }

    public static int count(ItemStack cord)
    {
        if (!isCord(cord)) return 0;
        var contents = cord.get(DataComponents.CONTAINER);
        if (contents == null) return 0;
        int count = 0;
        for (var ignored : contents.nonEmptyItems()) count++;
        return Math.min(count, SIZE);
    }
}
