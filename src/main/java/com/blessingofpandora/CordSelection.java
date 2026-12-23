package com.blessingofpandora;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** One selection per equipment traversal, in worn slot order and then socket order. */
final class CordSelection
{
    private final int limit = BlessingOfPandoraConfig.maxSameOrbCount();
    private final Map<Item, Integer> counts = limit > 0 ? new IdentityHashMap<>(PandoraCordContents.SIZE) : null;
    private final List<ItemStack> active = limit > 0 ? new ArrayList<>() : null;

    boolean admit(ItemStack bead)
    {
        if (limit == 0) return true;
        int used = counts.getOrDefault(bead.getItem(), 0);
        if (used >= limit) return false;
        counts.put(bead.getItem(), used + 1);
        active.add(bead);
        return true;
    }

    // While inspecting an equipped strand, give earlier strands the same priority as
    // the server. A detached inventory stack shows the preview for that strand alone.
    static CordSelection preview(Player player, ItemStack inspected)
    {
        var result = new CordSelection();
        if (player == null || result.limit == 0 || !BlessingOfPandoraConfig.cordEnabled()) return result;
        var worn = new ArrayList<ItemStack>();
        var inventory = CuriosApi.getCuriosInventory(player).orElse(null);
        if (inventory == null) return result;
        for (var handler : inventory.getCurios().values())
        {
            var stacks = handler.getStacks();
            for (int i = 0; i < stacks.getSlots(); i++)
            {
                var candidate = stacks.getStackInSlot(i);
                if (PandoraCordContents.isCord(candidate)) worn.add(candidate);
            }
        }
        int index = -1;
        for (int i = 0; i < worn.size(); i++)
        {
            if (worn.get(i) == inspected) { index = i; break; }
        }
        for (int i = 0; i < index; i++)
            for (ItemStack bead : PandoraCordContents.beads(worn.get(i))) result.admit(bead);
        return result;
    }

    // With a cap the winner can move to another cord without that cord receiving an
    // equip event. Reconcile the player's aggregate only when the selected beads change.
    // Uncapped games retain Curios' ordinary per-socket attribute lifecycle.
    private record Applied(List<ItemStack> snapshot, Multimap<Attribute, AttributeModifier> modifiers)
    {
        boolean matches(List<ItemStack> next)
        {
            if (snapshot.size() != next.size()) return false;
            for (int i = 0; i < next.size(); i++)
                if (!ItemStack.matches(snapshot.get(i), next.get(i))) return false;
            return true;
        }
    }

    private static final Map<Player, Applied> APPLIED = new WeakHashMap<>();

    static void applyLimited(Player player, CordSelection current)
    {
        var old = APPLIED.get(player);
        var next = current == null ? List.<ItemStack>of() : current.active;
        if (next.isEmpty())
        {
            if (old != null)
            {
                player.getAttributes().removeAttributeModifiers(old.modifiers());
                APPLIED.remove(player);
            }
            return;
        }
        boolean changed = old == null || !old.matches(next);
        Multimap<Attribute, AttributeModifier> modifiers = changed ? LinkedHashMultimap.create() : null;
        for (int i = 0; i < next.size(); i++)
        {
            var bead = next.get(i);
            if (!changed && !PandoraCordEffects.needsTick(bead)) continue;
            var context = new SlotContext("pandora_charm", player, i, false, true);
            if (changed)
            {
                var curio = CuriosApi.getCurio(bead).orElse(null);
                if (curio != null)
                    modifiers.putAll(curio.getAttributeModifiers(context, new java.util.UUID(0x89a64aa533ef45a3L, 0xa9926fa870858ff0L + i)));
            }
            if (player.isAlive() && !player.isSpectator()) PandoraCordEffects.tickBead(context, bead);
        }
        if (changed)
        {
            if (old != null) player.getAttributes().removeAttributeModifiers(old.modifiers());
            player.getAttributes().addTransientAttributeModifiers(modifiers);
            APPLIED.put(player, new Applied(next.stream().map(ItemStack::copy).toList(), modifiers));
        }
    }
}
