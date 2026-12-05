package com.blessingofpandora;

import dev.xkmc.pandora.init.registrate.PandoraItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import java.util.ArrayList;
import java.util.List;

/** Transforms only the initial necklace reward, never an existing player inventory. */
public final class StartingGiftContents {
    private StartingGiftContents() {}

    public static List<ItemStack> configure(ItemStack necklace, boolean giveNecklace, boolean giveCurses) {
        if (giveNecklace) {
            ItemStack result = necklace.copy();
            if (!giveCurses) result.remove(PandoraItems.DC_ITEMS.get());
            return List.of(result);
        }
        List<ItemStack> result = new ArrayList<>();
        if (giveCurses) {
            necklace.getOrDefault(PandoraItems.DC_ITEMS.get(), ItemContainerContents.EMPTY)
                    .stream().filter(stack -> !stack.isEmpty()).map(ItemStack::copy).forEach(result::add);
        }
        return result;
    }
}
