package com.blessingofpandora;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.SlotContext;

import java.util.UUID;

/** The wearer owns the two modifiers, so unequipping a duplicate cannot revoke the original. */
public final class BlessingAttributes
{
    private static final Attribute REALITY =
            ForgeRegistries.ATTRIBUTES.getValue(ResourceLocation.parse("curseofpandora:reality_index"));
    private static final Attribute TOLERANCE =
            ForgeRegistries.ATTRIBUTES.getValue(ResourceLocation.parse("curseofpandora:spell_tolerance"));
    private static final UUID REALITY_ID = UUID.fromString("b1e55b1e-1600-4000-8000-000000000007");
    private static final UUID TOLERANCE_ID = UUID.fromString("b1e55b1e-1600-4000-8000-000000000008");

    private BlessingAttributes() {}

    static AttributeInstance apply(LivingEntity wearer, int active)
    {
        int kinds = Integer.bitCount(active);
        int reality = kinds + (BlessingBenefits.contains(active, BlessingDefinitions.FEARLESSNESS) ? 1 : 0);
        apply(wearer, TOLERANCE, TOLERANCE_ID, "spell_tolerance", kinds);
        return apply(wearer, REALITY, REALITY_ID, "reality_index", reality);
    }

    private static AttributeInstance apply(LivingEntity wearer, Attribute attribute, UUID id,
                                           String name, int amount)
    {
        if (attribute == null) return null;
        AttributeInstance instance = BlessingBenefits.neededAttribute(wearer, attribute, id, amount > 0);
        BlessingBenefits.setModifier(instance, id, name, AttributeModifier.Operation.ADDITION, amount, amount > 0);
        return instance;
    }

    /** Only expose individual amounts for previews. Curios assigns a different id to each worn copy. */
    public static Multimap<Attribute, AttributeModifier> get(
            BlessingDefinitions definition, SlotContext slotContext, UUID uuid, ItemStack stack)
    {
        Multimap<Attribute, AttributeModifier> modifiers = HashMultimap.create();
        if (slotContext.entity() != null) return modifiers;
        double amount = definition == BlessingDefinitions.FEARLESSNESS ? 2.0 : 1.0;
        if (REALITY != null)
            modifiers.put(REALITY, new AttributeModifier(uuid, definition.id() + "_reality", amount, AttributeModifier.Operation.ADDITION));
        if (TOLERANCE != null)
            modifiers.put(TOLERANCE, new AttributeModifier(uuid, definition.id() + "_reality_spell_tolerance", 1.0, AttributeModifier.Operation.ADDITION));
        return modifiers;
    }
}
