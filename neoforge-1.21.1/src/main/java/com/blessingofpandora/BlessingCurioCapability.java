package com.blessingofpandora;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.minecraft.core.Holder;
import top.theillusivec4.curios.api.CuriosCapability;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurio;

import java.util.List;


public final class BlessingCurioCapability
{
    private static final ResourceLocation CAPABILITY_ID =
            ResourceLocation.parse(BlessingOfPandora.MODID + ":blessing_curio");

    private BlessingCurioCapability()
    {
    }

    public static void register(RegisterCapabilitiesEvent event)
    {
        for (BlessingDefinitions definition : BlessingDefinitions.values())
        {
            var item = definition.curseItem();
            if (item == null) continue;
            event.registerItem(CuriosCapability.ITEM, (stack, context) -> {
                BlessingDefinitions blessing = BlessingNbt.getBlessing(stack);
                return blessing == null ? null : new BlessingStackCurio(stack, blessing);
            }, item);
        }
    }

    private record BlessingStackCurio(
            ItemStack stack, BlessingDefinitions definition) implements ICurio
    {
        @Override
        public ItemStack getStack()
        {
            return stack;
        }

        @Override
        public Multimap<Holder<Attribute>, AttributeModifier> getAttributeModifiers(
                SlotContext slotContext, ResourceLocation uuid)
        {
            LivingEntity wearer = slotContext.entity();
            if (wearer == null || BlessingOwners.isUsableBy(stack, wearer))
            {
                return BlessingAttributes.get(definition, slotContext, uuid, stack);
            }
            return HashMultimap.create();
        }

        @Override
        public List<Component> getSlotsTooltip(List<Component> tooltips, net.minecraft.world.item.Item.TooltipContext context)
        {
            return BlessingNbt.withoutBlankLines(tooltips);
        }

        @Override
        public List<Component> getAttributesTooltip(List<Component> tooltips, net.minecraft.world.item.Item.TooltipContext context)
        {
            return List.of();
        }

        @Override
        public boolean canUnequip(SlotContext slotContext)
        {
            return true;
        }
    }
}
