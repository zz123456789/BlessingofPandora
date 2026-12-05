package com.blessingofpandora;

import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import net.minecraft.resources.ResourceLocation;

@EventBusSubscriber(modid = BlessingOfPandora.MODID)
public final class PandoraCurseHandler
{
    private static final ResourceLocation MAX_HEALTH_MODIFIER =
            ResourceLocation.fromNamespaceAndPath(BlessingOfPandora.MODID, "modifier/" + "b1e55b1e-4d52-4a54-9e1e-000000000002");
    private static final double MAX_HEALTH_PER_ITEM = -2.0;
    private static final String ENCHANTMENT_ID = "blessingofpandora:pandora_curse";

    private PandoraCurseHandler()
    {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event)
    {
        if (event.getEntity().level().isClientSide)
        {
            return;
        }

        Player player = event.getEntity();
        int count = countPandoraCurseItems(player);
        applyMaxHealthModifier(player, count);
    }

    private static int countPandoraCurseItems(Player player)
    {
        int count = 0;
        if (hasPandoraCurse(player.getMainHandItem(), player))
        {
            count++;
        }
        if (hasPandoraCurse(player.getOffhandItem(), player))
        {
            count++;
        }
        for (ItemStack stack : player.getArmorSlots())
        {
            if (hasPandoraCurse(stack, player))
            {
                count++;
            }
        }

        int[] total = {count};
        EquippedPandora.forEach(player, stack -> {
            if (hasPandoraCurse(stack, player)) total[0]++;
        });
        return total[0];
    }

    private static boolean hasPandoraCurse(ItemStack stack, Player player)
    {
        // Dynamic item providers remain authoritative on every tick, including
        // providers whose result changes without changing equipment or NBT.
        return !stack.isEmpty() && EnchantmentHelper.getItemEnchantmentLevel(
                PandoraCurseEnchantment.resolve(player.registryAccess()), stack) > 0;
    }

    /** Default Forge NBT semantics, without reparsing every enchantment ID into a ResourceLocation. */
    public static int storedEnchantmentLevel(ItemStack stack)
    {
        if (stack.isEmpty()) return 0;
        var holder = PandoraCurseEnchantment.stored(stack);
        return holder == null ? 0 : stack.getTagEnchantments().getLevel(holder);
    }

    private static void applyMaxHealthModifier(Player player, int count)
    {
        if (count == 0 && !player.getAttributes().hasModifier(Attributes.MAX_HEALTH, MAX_HEALTH_MODIFIER)) return;
        AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null)
        {
            return;
        }

        double amount = MAX_HEALTH_PER_ITEM * count;
        AttributeModifier existing = maxHealth.getModifier(MAX_HEALTH_MODIFIER);
        if (existing != null && existing.amount() == amount)
        {
            return;
        }
        if (existing != null)
        {
            maxHealth.removeModifier(MAX_HEALTH_MODIFIER);
        }
        if (amount != 0.0)
        {
            maxHealth.addTransientModifier(new AttributeModifier(MAX_HEALTH_MODIFIER, amount,
                    AttributeModifier.Operation.ADD_VALUE));
        }
    }
}
