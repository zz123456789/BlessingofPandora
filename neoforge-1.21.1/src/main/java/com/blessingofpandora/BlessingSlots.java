package com.blessingofpandora;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import java.util.ArrayList;
import net.minecraft.resources.ResourceLocation;

/** Equipment-owned slots, independent of Curios' remove/reapply cycle for ItemStack NBT. */
@EventBusSubscriber(modid = BlessingOfPandora.MODID)
public final class BlessingSlots
{
    private static final String[] TYPES = {"necklace", "bracelet", "curio", "hands", "charm"};
    private static final ResourceLocation[] IDS = {
            ResourceLocation.fromNamespaceAndPath(BlessingOfPandora.MODID, "modifier/" + "b1e55b1e-1630-4000-8000-000000000001"),
            ResourceLocation.fromNamespaceAndPath(BlessingOfPandora.MODID, "modifier/" + "b1e55b1e-1630-4000-8000-000000000002"),
            ResourceLocation.fromNamespaceAndPath(BlessingOfPandora.MODID, "modifier/" + "b1e55b1e-1630-4000-8000-000000000003"),
            ResourceLocation.fromNamespaceAndPath(BlessingOfPandora.MODID, "modifier/" + "b1e55b1e-1630-4000-8000-000000000004"),
            ResourceLocation.fromNamespaceAndPath(BlessingOfPandora.MODID, "modifier/" + "b1e55b1e-1630-4000-8000-000000000005")
    };

    private BlessingSlots() {}

    static int[] newCounts() { return new int[TYPES.length]; }

    private static int type(BlessingDefinitions definition)
    {
        return switch (definition) {
            case FREEDOM -> 0;
            case INFINITY -> 1;
            case SPIRIT -> 2;
            case FEARLESSNESS, LIBERATION -> 3;
            case REQUIEM -> 4;
            case STRENGTH -> -1;
        };
    }

    static void count(int[] counts, BlessingDefinitions definition)
    {
        int index = type(definition);
        if (index >= 0) counts[index] += definition == BlessingDefinitions.REQUIEM ? 3 : 1;
    }

    /** Called once after the full equipment scan, never inside an attribute/capability callback. */
    static void apply(ICuriosItemHandler inventory, int[] counts)
    {
        // NeoForge Curios updates at EntityTick.Post/NORMAL. This scan runs at LOWEST,
        // after both Curios and Pandora's PlayerTick.Post curse tokens. Replacement
        // curse capacity is already present, so apply the final counts immediately.
        for (int i = 0; i < TYPES.length; i++)
        {
            ICurioStacksHandler handler = inventory.getCurios().get(TYPES[i]);
            if (handler == null) continue;
            setCount(handler, i, counts[i]);
        }
    }

    private static void setCount(ICurioStacksHandler handler, int index, double count)
    {
        AttributeModifier old = handler.getModifiers().get(IDS[index]);
        if (old != null && old.amount() == count
                && old.operation() == AttributeModifier.Operation.ADD_VALUE)
        {
            handler.getCachedModifiers().remove(old);
            if (!handler.getPermanentModifiers().contains(old)) handler.addPermanentModifier(old);
            return;
        }
        // No getStacks/update between removal and addition: consumers see only the final size.
        if (old != null)
        {
            handler.getCachedModifiers().remove(old);
            handler.removeModifier(IDS[index]);
        }
        if (count > 0)
        {
            // Persist through login so Curios' cached-modifier cleanup cannot briefly shrink slots.
            handler.addPermanentModifier(new AttributeModifier(IDS[index], count,
                    AttributeModifier.Operation.ADD_VALUE));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void beforeCuriosTick(EntityTickEvent.Pre event)
    {
        if (!(event.getEntity() instanceof LivingEntity wearer)) return;
        if (wearer.level().isClientSide) return;
        CuriosApi.getCuriosInventory(wearer).ifPresent(BlessingSlots::migrateCachedSlots);
    }

    /** Hand off only our 1.6.2 saved modifiers before Curios clears its deserialization cache. */
    private static void migrateCachedSlots(ICuriosItemHandler inventory)
    {
        for (int i = 0; i < TYPES.length; i++)
        {
            ICurioStacksHandler handler = inventory.getCurios().get(TYPES[i]);
            if (handler == null || handler.getCachedModifiers().isEmpty()) continue;
            double migrated = 0;
            var legacy = new ArrayList<AttributeModifier>();
            for (AttributeModifier modifier : new ArrayList<>(handler.getCachedModifiers()))
            {
                if (modifier.operation() != AttributeModifier.Operation.ADD_VALUE
                        || !isLegacyName(i, modifier.id().getPath())) continue;
                migrated += modifier.amount();
                legacy.add(modifier);
            }
            if (migrated > 0)
            {
                AttributeModifier current = handler.getModifiers().get(IDS[i]);
                setCount(handler, i, Math.max(migrated, current == null ? 0 : current.amount()));
                for (AttributeModifier modifier : legacy)
                {
                    handler.getCachedModifiers().remove(modifier);
                    handler.removeModifier(modifier.id());
                }
            }
        }
    }

    private static boolean isLegacyName(int index, String name)
    {
        return switch (index) {
            case 0 -> name.equals("blessing_of_freedom_necklace");
            case 1 -> name.equals("blessing_of_infinity_bracelet");
            case 2 -> name.equals("blessing_of_spirit_curio");
            case 3 -> name.equals("blessing_of_fearlessness_hands")
                    || name.equals("blessing_of_liberation_hands");
            case 4 -> name.equals("blessing_of_requiem_charm");
            default -> false;
        };
    }

}
