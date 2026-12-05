package com.blessingofpandora;

import dev.xkmc.pandora.content.base.IPandoraHolder;
import dev.xkmc.pandora.content.core.PandoraCurioStacksHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandlerModifiable;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.function.Predicate;

/** A writable physical slot, including a pearl inside an equipped Pandora holder. */
record WornPandoraSlot(IItemHandlerModifiable handler, int index, ItemStack stack)
{
    @Nullable
    static WornPandoraSlot find(LivingEntity wearer, Predicate<ItemStack> matches)
    {
        var inventory = CuriosApi.getCuriosInventory(wearer).orElse(null);
        if (inventory == null) return null;
        for (var slots : inventory.getCurios().values())
        {
            // This is a projection of the holders below. Its coordinates can be stale
            // when a necklace moves between equally sized Curios slots.
            if (slots instanceof PandoraCurioStacksHandler) continue;
            var worn = slots.getStacks();
            for (int i = 0; i < worn.getSlots(); i++)
            {
                ItemStack stack = worn.getStackInSlot(i);
                if (stack.isEmpty()) continue;
                if (matches.test(stack)) return new WornPandoraSlot(worn, i, stack);
                if (!(stack.getItem() instanceof IPandoraHolder holder)) continue;
                var contents = holder.getCap(stack).orElse(null);
                if (contents == null) continue;
                for (int j = 0; j < contents.getSlots(); j++)
                {
                    ItemStack child = contents.getStackInSlot(j);
                    if (!child.isEmpty() && matches.test(child))
                        return new WornPandoraSlot(contents, j, child);
                }
            }
        }
        return null;
    }
}
