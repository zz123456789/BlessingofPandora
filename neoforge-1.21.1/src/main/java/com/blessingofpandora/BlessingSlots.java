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

    /** One bit per usable blessing. The two distinct hand bonuses still stack. */
    static int slotCount(int active, int index)
    {
        return switch (index) {
            case 0 -> (active >>> BlessingDefinitions.FREEDOM.ordinal()) & 1;
            case 1 -> (active >>> BlessingDefinitions.INFINITY.ordinal()) & 1;
            case 2 -> (active >>> BlessingDefinitions.SPIRIT.ordinal()) & 1;
            case 3 -> Integer.bitCount(active & ((1 << BlessingDefinitions.FEARLESSNESS.ordinal())
                    | (1 << BlessingDefinitions.LIBERATION.ordinal())));
            case 4 -> ((active >>> BlessingDefinitions.REQUIEM.ordinal()) & 1) * 3;
            default -> 0;
        };
    }

    /** Called once after the full equipment scan, never inside an attribute/capability callback. */
    static void apply(ICuriosItemHandler inventory, int active)
    {
        // NeoForge Curios updates at EntityTick.Post/NORMAL. This scan runs at LOWEST,
        // after both Curios and Pandora's PlayerTick.Post curse tokens. Replacement
        // curse capacity is already present, so apply the final counts immediately.
        var handlers = inventory.getCurios();
        for (int i = 0; i < TYPES.length; i++)
        {
            ICurioStacksHandler handler = handlers.get(TYPES[i]);
            if (handler == null) continue;
            setCount(handler, i, slotCount(active, i));
        }
    }

    private static void setCount(ICurioStacksHandler handler, int index, double count)
    {
        AttributeModifier old = handler.getModifiers().get(IDS[index]);
        if (old != null && old.amount() == count
                && old.operation() == AttributeModifier.Operation.ADD_VALUE)
        {
            // Curios 9 copies these sets on access. Permanent entries need no promotion.
            if (!handler.getPermanentModifiers().contains(old))
            {
                handler.getCachedModifiers().remove(old);
                handler.addPermanentModifier(old);
            }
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
        var handlers = inventory.getCurios();
        for (int i = 0; i < TYPES.length; i++)
        {
            ICurioStacksHandler handler = handlers.get(TYPES[i]);
            if (handler == null) continue;
            var cached = handler.getCachedModifiers();
            if (cached.isEmpty()) continue;
            double migrated = 0;
            var legacy = new ArrayList<AttributeModifier>();
            for (AttributeModifier modifier : cached)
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
