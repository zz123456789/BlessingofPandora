package com.blessingofpandora;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import top.theillusivec4.curios.api.SlotContext;
import net.minecraft.core.Holder;

/** The wearer owns the two modifiers, so unequipping a duplicate cannot revoke the original. */
public final class BlessingAttributes
{
    private static final Holder<Attribute> REALITY =
            BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.parse("curseofpandora:reality_index")).orElse(null);
    private static final Holder<Attribute> TOLERANCE =
            BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.parse("curseofpandora:spell_tolerance")).orElse(null);
    private static final ResourceLocation REALITY_ID = ResourceLocation.fromNamespaceAndPath(BlessingOfPandora.MODID, "modifier/reality_index");
    private static final ResourceLocation TOLERANCE_ID = ResourceLocation.fromNamespaceAndPath(BlessingOfPandora.MODID, "modifier/spell_tolerance");

    private BlessingAttributes() {}

    static AttributeInstance apply(LivingEntity wearer, int active)
    {
        int kinds = Integer.bitCount(active);
        int reality = kinds + (BlessingBenefits.contains(active, BlessingDefinitions.FEARLESSNESS) ? 1 : 0);
        apply(wearer, TOLERANCE, TOLERANCE_ID, "spell_tolerance", kinds);
        return apply(wearer, REALITY, REALITY_ID, "reality_index", reality);
    }

    private static AttributeInstance apply(LivingEntity wearer, Holder<Attribute> attribute, ResourceLocation id,
                                           String name, int amount)
    {
        if (attribute == null) return null;
        AttributeInstance instance = BlessingBenefits.neededAttribute(wearer, attribute, id, amount > 0);
        BlessingBenefits.setModifier(instance, id, name, AttributeModifier.Operation.ADD_VALUE, amount, amount > 0);
        return instance;
    }

    /** Only expose individual amounts for previews. Curios assigns a different id to each worn copy. */
    public static Multimap<Holder<Attribute>, AttributeModifier> get(
            BlessingDefinitions definition, SlotContext slotContext, ResourceLocation uuid, ItemStack stack)
    {
        if (slotContext.entity() != null) return ImmutableMultimap.of();
        Multimap<Holder<Attribute>, AttributeModifier> modifiers = HashMultimap.create();
        double amount = definition == BlessingDefinitions.FEARLESSNESS ? 2.0 : 1.0;
        if (REALITY != null)
            modifiers.put(REALITY, new AttributeModifier(uuid, amount, AttributeModifier.Operation.ADD_VALUE));
        if (TOLERANCE != null)
            modifiers.put(TOLERANCE, new AttributeModifier(uuid, 1.0, AttributeModifier.Operation.ADD_VALUE));
        return modifiers;
    }
}
