package com.blessingofpandora;

import com.google.common.collect.Multimap;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.CuriosCapability;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurio;

import java.util.List;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = BlessingOfPandora.MODID)
public final class BlessingCurioCapability
{
    private static final ResourceLocation CAPABILITY_ID =
            ResourceLocation.parse(BlessingOfPandora.MODID + ":blessing_curio");

    private BlessingCurioCapability()
    {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void attach(AttachCapabilitiesEvent<ItemStack> event)
    {
        ItemStack stack = event.getObject();
        if (BlessingDefinitions.fromCurseItem(stack) == null)
        {
            return;
        }
        Provider provider = new Provider(stack);
        event.addCapability(CAPABILITY_ID, provider);
        event.addListener(provider);
    }

    private static final class Provider implements ICapabilityProvider, Runnable
    {
        private final ItemStack stack;
        private BlessingDefinitions cachedDefinition;
        private LazyOptional<ICurio> cached = LazyOptional.empty();

        Provider(ItemStack stack)
        {
            this.stack = stack;
        }

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side)
        {
            if (capability != CuriosCapability.ITEM) return LazyOptional.empty();
            // A pearl can change form in-place. Cache just its wrapper, never whether it
            // is equipped, who can use it, or any of its computed attributes.
            BlessingDefinitions definition = BlessingNbt.getBlessing(stack);
            if (definition != cachedDefinition || (definition != null && !cached.isPresent()))
            {
                replace(definition);
            }
            return cached.cast();
        }

        private void replace(BlessingDefinitions definition)
        {
            LazyOptional<ICurio> previous = cached;
            cachedDefinition = definition;
            cached = definition == null ? LazyOptional.empty()
                    : LazyOptional.of(() -> new BlessingStackCurio(stack, definition));
            // Install the new state before notifying listeners which might query the stack again.
            if (previous.isPresent()) previous.invalidate();
        }

        @Override public void run()
        {
            replace(null);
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
        public Multimap<Attribute, AttributeModifier> getAttributeModifiers(
                SlotContext slotContext, UUID uuid)
        {
            return BlessingAttributes.get(definition, slotContext, uuid, stack);
        }

        @Override
        public List<Component> getSlotsTooltip(List<Component> tooltips)
        {
            return BlessingNbt.withoutBlankLines(tooltips);
        }

        @Override
        public List<Component> getAttributesTooltip(List<Component> tooltips)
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
