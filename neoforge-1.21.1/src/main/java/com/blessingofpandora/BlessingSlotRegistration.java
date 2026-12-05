package com.blessingofpandora;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.ISlotType;
import top.theillusivec4.curios.api.type.capability.ICurio;

/** A missing player slot needs a zero base, without changing any global or existing slot definition. */
public final class BlessingSlotRegistration
{
    private static final ResourceLocation TAG_VALIDATOR = ResourceLocation.parse("curios:tag");
    private static final ResourceLocation DEFAULT_CHARM_ICON = ResourceLocation.parse("curios:slot/empty_charm_slot");
    private BlessingSlotRegistration() {}

    /** The caller caches the result until Curios replaces its resource-derived source map. */
    public static Map<String, ISlotType> withMissingPlayerCharm(
            EntityType<?> entity, Map<String, ISlotType> slots, Object manager)
    {
        if (entity != EntityType.PLAYER || slots.containsKey("charm")) return slots;
        Map<String, ISlotType> result = new HashMap<>(slots);
        result.put("charm", new ZeroBaseCharm(globalCharm(manager)));
        return Map.copyOf(result);
    }

    private static ISlotType globalCharm(Object manager)
    {
        boolean client = manager == top.theillusivec4.curios.common.data.CuriosEntityManager.CLIENT;
        return CuriosApi.getSlot("charm", client).orElse(null);
    }

    private static final class ZeroBaseCharm implements ISlotType
    {
        private final ISlotType template;
        private final Set<ResourceLocation> validators;

        private ZeroBaseCharm(ISlotType template)
        {
            this.template = template;
            this.validators = template == null ? Set.of(TAG_VALIDATOR) : Set.copyOf(template.getValidators());
        }

        @Override public String getIdentifier() { return "charm"; }
        @Override public int getSize() { return 0; }
        @Override public ResourceLocation getIcon()
        {
            return template == null ? DEFAULT_CHARM_ICON : template.getIcon();
        }
        @Override public int getOrder() { return template == null ? 200 : template.getOrder(); }
        @Override public boolean useNativeGui() { return template == null || template.useNativeGui(); }
        @Override public boolean hasCosmetic() { return template != null && template.hasCosmetic(); }
        @Override public boolean canToggleRendering() { return template == null || template.canToggleRendering(); }
        @Override public ICurio.DropRule getDropRule()
        {
            return template == null ? ICurio.DropRule.DEFAULT : template.getDropRule();
        }
        @Override public int getPriority() { return template == null ? 0 : template.getPriority(); }
        @Override public boolean isVisible() { return template == null || template.isVisible(); }
        @Override public Set<ResourceLocation> getValidators() { return validators; }
        @Override public int compareTo(ISlotType other)
        {
            int order = Integer.compare(getOrder(), other.getOrder());
            return order == 0 ? getIdentifier().compareTo(other.getIdentifier()) : order;
        }
    }
}
