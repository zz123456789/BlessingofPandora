package com.blessingofpandora;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import top.theillusivec4.curios.api.SlotContext;

import net.minecraft.core.Holder;

public final class BlessingAttributes
{
    private static final ResourceLocation REALITY_INDEX =
            ResourceLocation.parse("curseofpandora:reality_index");
    private static final ResourceLocation SPELL_TOLERANCE =
            ResourceLocation.parse("curseofpandora:spell_tolerance");

    private BlessingAttributes()
    {
    }

    public static Multimap<Holder<Attribute>, AttributeModifier> get(
            BlessingDefinitions definition, SlotContext slotContext, ResourceLocation uuid, ItemStack stack)
    {
        Multimap<Holder<Attribute>, AttributeModifier> modifiers = HashMultimap.create();
        addReality(modifiers, uuid, definition.id() + "_reality",
                definition == BlessingDefinitions.FEARLESSNESS ? 2.0 : 1.0);
        // Extra slots have a stable equipment lifecycle in BlessingSlots. Returning a
        // SlotAttribute here would revoke them whenever Curios observes any NBT change.
        return modifiers;
    }

    private static void addReality(
            Multimap<Holder<Attribute>, AttributeModifier> modifiers,
            ResourceLocation uuid, String name, double amount)
    {
        Holder<Attribute> reality = BuiltInRegistries.ATTRIBUTE.getHolder(REALITY_INDEX).orElse(null);
        if (reality != null)
        {
            modifiers.put(reality, new AttributeModifier(
                    uuid, amount, AttributeModifier.Operation.ADD_VALUE));
        }
        Holder<Attribute> spellTolerance = BuiltInRegistries.ATTRIBUTE.getHolder(SPELL_TOLERANCE).orElse(null);
        if (spellTolerance != null)
        {
            modifiers.put(spellTolerance, new AttributeModifier(
                    uuid, 1.0, AttributeModifier.Operation.ADD_VALUE));
        }
    }
}
