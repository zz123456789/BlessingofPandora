package com.blessingofpandora;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public final class BlessingOwners
{
    private static final ResourceKey<EntityType<?>> MAID_TYPE = ResourceKey.create(
            Registries.ENTITY_TYPE, ResourceLocation.parse("touhou_little_maid:maid"));

    private BlessingOwners()
    {
    }

    public static String ownerId(ItemStack stack)
    {
        if (ItemData.has(stack) && ItemData.contains(stack, BlessingNbt.OWNER_TAG))
        {
            return ItemData.string(stack, BlessingNbt.OWNER_TAG);
        }
        return "";
    }

    public static boolean isOwner(ItemStack stack, UUID uuid)
    {
        String owner = ownerId(stack);
        return owner.isEmpty() || uuid != null && owner.equals(uuid.toString());
    }

    public static boolean isUsableBy(ItemStack stack, LivingEntity wearer)
    {
        return BlessingNbt.isBlessing(stack) && hasUsableOwner(stack, wearer);
    }

    /** Ownership only; callers already established that this stack is a blessing. */
    static boolean hasUsableOwner(ItemStack stack, LivingEntity wearer)
    {
        if (!LoveOrbRegistration.enabledAtStartup() && wearer instanceof TamableAnimal && isMaid(wearer))
            return false;
        String owner = ownerId(stack);
        if (owner.isEmpty())
        {
            return true;
        }
        // Entity maintains this string alongside its UUID, including setUUID/load updates.
        // Reuse it for players instead of formatting a new string for every equipped blessing.
        if (wearer instanceof Player player) return owner.equals(player.getStringUUID());
        UUID effectiveOwner = effectiveOwnerUuid(wearer);
        return effectiveOwner != null && owner.equals(effectiveOwner.toString());
    }

    public static UUID effectiveOwnerUuid(LivingEntity wearer)
    {
        if (wearer instanceof Player player)
        {
            return player.getUUID();
        }
        if (wearer instanceof TamableAnimal tamed)
        {
            return tamed.getOwnerUUID();
        }
        return null;
    }

    public static boolean isMaid(LivingEntity wearer)
    {
        return wearer.getType().builtInRegistryHolder().is(MAID_TYPE);
    }
}
