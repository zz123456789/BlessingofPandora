package com.blessingofpandora;

import dev.xkmc.pandora.content.base.IPandoraHolder;
import dev.xkmc.pandora.init.registrate.PandoraItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Pandora 1.21 stores contained charms in a component, without inherited Curios slots. */
public final class EquippedPandora {
    private EquippedPandora() {}

    static boolean active(ICurioStacksHandler slots, int index) {
        var flags = slots.getActiveStates();
        return index >= flags.size() || flags.get(index);
    }

    /** Returned stacks are read-only; use visitMutable and its handler to make changes. */
    public static Iterable<ItemStack> contents(ItemStack holder) {
        if (!(holder.getItem() instanceof IPandoraHolder item)) return List.of();
        var contents = holder.get(PandoraItems.DC_ITEMS.get());
        // Vanilla's nonEmptyItems exposes immutable-component contents without copying each stack.
        // Malformed/oversized components must not activate charms beyond the holder's real capacity.
        return contents != null && contents.getSlots() <= item.getSlots(holder)
                ? contents.nonEmptyItems() : IPandoraHolder.getItems(holder);
    }

    public static void forEach(LivingEntity wearer, Consumer<ItemStack> action) {
        CuriosApi.getCuriosInventory(wearer).ifPresent(inventory -> forEach(inventory, action));
    }

    public static void forEach(ICuriosItemHandler inventory, Consumer<ItemStack> action) {
        for (ICurioStacksHandler slots : inventory.getCurios().values()) {
            var stacks = slots.getStacks();
            for (int i = 0; i < stacks.getSlots(); i++) {
                ItemStack stack = stacks.getStackInSlot(i);
                if (stack.isEmpty() || !active(slots, i)) continue;
                action.accept(stack);
                for (ItemStack child : contents(stack)) if (!child.isEmpty()) action.accept(child);
            }
        }
    }

    /** Result is read-only. Call copy() before changing it. */
    public static ItemStack find(LivingEntity wearer, Predicate<ItemStack> predicate) {
        return find(wearer, predicate, true);
    }

    static ItemStack find(LivingEntity wearer, Predicate<ItemStack> predicate, boolean activeOnly) {
        var inventory = CuriosApi.getCuriosInventory(wearer).orElse(null);
        if (inventory == null) return ItemStack.EMPTY;
        for (var slots : inventory.getCurios().values()) {
            var stacks = slots.getStacks();
            for (int i = 0; i < stacks.getSlots(); i++) {
                ItemStack stack = stacks.getStackInSlot(i);
                if (stack.isEmpty() || (activeOnly && !active(slots, i))) continue;
                if (predicate.test(stack)) return stack;
                for (ItemStack child : contents(stack)) {
                    if (!child.isEmpty() && predicate.test(child)) return child;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    @FunctionalInterface
    public interface MutableSlotVisitor {
        boolean visit(IItemHandlerModifiable handler, int index, ItemStack stack);
    }

    /** The visitor must setStackInSlot on the supplied handler; true stops the scan. */
    public static boolean visitMutable(LivingEntity wearer, MutableSlotVisitor action) {
        var inventory = CuriosApi.getCuriosInventory(wearer).orElse(null);
        if (inventory == null) return false;
        for (var slots : inventory.getCurios().values()) {
            var stacks = slots.getStacks();
            for (int i = 0; i < stacks.getSlots(); i++) {
                ItemStack stack = stacks.getStackInSlot(i);
                if (stack.isEmpty() || !active(slots, i)) continue;
                if (action.visit(stacks, i, stack)) return true;
                if (stack.getItem() instanceof IPandoraHolder holder) {
                    var items = holder.getCap(stack).orElse(null);
                    if (items == null) continue;
                    for (int j = 0; j < items.getSlots(); j++) {
                        ItemStack child = items.getStackInSlot(j);
                        if (!child.isEmpty() && action.visit(items, j, child)) return true;
                    }
                }
            }
        }
        return false;
    }
}
