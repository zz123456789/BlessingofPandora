package com.blessingofpandora;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.ArrayList;
import java.util.List;

public final class BlessingNbt
{
    public static final String BLESSING_TAG = "blessingofpandora:blessing";
    public static final String BLESSING_ID_TAG = "blessingofpandora:blessing_id";
    public static final String OWNER_TAG = "blessingofpandora:owner";
    public static final int HIDE_ENCHANTMENTS = 1;

    private BlessingNbt()
    {
    }

    public static boolean isBlessing(ItemStack stack)
    {
        return ItemData.has(stack) && ItemData.bool(stack, BLESSING_TAG);
    }

    public static boolean isBlessing(ItemStack stack, BlessingDefinitions definition)
    {
        return definition.matches(stack);
    }

    public static String blessingId(ItemStack stack)
    {
        if (ItemData.has(stack) && ItemData.contains(stack, BLESSING_ID_TAG))
        {
            return ItemData.string(stack, BLESSING_ID_TAG);
        }
        return "";
    }

    public static BlessingDefinitions getBlessing(ItemStack stack)
    {
        if (!isBlessing(stack))
        {
            return null;
        }
        BlessingDefinitions definition = BlessingDefinitions.byId(blessingId(stack));
        // Tooltips and capabilities historically fall back to the item even for an unknown ID.
        return definition != null ? definition : BlessingDefinitions.fromCurseItem(stack);
    }

    /** Strict equipped identity, unlike the permissive tooltip/capability fallback above. */
    static BlessingDefinitions getUsableBlessing(ItemStack stack, LivingEntity wearer)
    {
        return getUsableBlessing(stack, wearer, -1);
    }

    /** Filter by the remaining kinds before doing registry and ownership checks. */
    static BlessingDefinitions getUsableBlessing(ItemStack stack, LivingEntity wearer, int wanted)
    {
        if (wanted == 0 || stack.isEmpty()) return null;
        var data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        CompoundTag tag = data.getUnsafe(); // Read-only. Never modify a live component.
        if (!tag.getBoolean(BLESSING_TAG)) return null;
        String id = tag.getString(BLESSING_ID_TAG);
        BlessingDefinitions definition = id.isEmpty()
                ? BlessingDefinitions.fromCurseItem(stack) : BlessingDefinitions.byId(id);
        if (definition == null || (wanted & (1 << definition.ordinal())) == 0) return null;
        Item curse = definition.curseItem();
        return curse != null && stack.is(curse) && BlessingOwners.hasUsableOwner(stack, wearer)
                ? definition : null;
    }

    public static ItemStack createStack(BlessingDefinitions definition)
    {
        Item curse = definition.curseItem();
        if (curse == null)
        {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(curse);
        convertToBlessing(stack, definition);
        return stack;
    }

    public static void convertToBlessing(ItemStack stack, BlessingDefinitions definition)
    {
        convertToBlessing(stack, definition, null);
    }

    public static void convertToBlessing(
            ItemStack stack, BlessingDefinitions definition, java.util.UUID owner)
    {
        CompoundTag tag = ItemData.read(stack);
        if (definition == BlessingDefinitions.LIBERATION && !isBlessing(stack)
                && BlessingOfPandoraConfig.SEVENTH_CLEAR_CURSE_ENCHANTMENTS.get())
        {
            CurseEnchantments.removeStoredCurses(stack);
        }
        tag.putBoolean(BLESSING_TAG, true);
        tag.putString(BLESSING_ID_TAG, definition.id());
        if (owner != null)
        {
            tag.putString(OWNER_TAG, owner.toString());
        }
        ItemData.write(stack, tag);
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(definition.modelData()));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        setEnchantmentTooltip(stack, false);
        stack.set(DataComponents.CUSTOM_NAME,
                Component.translatable(definition.nameKey()).withStyle(ChatFormatting.GOLD));
    }

    public static void revertToCurse(ItemStack stack)
    {
        if (stack.isEmpty() || !isBlessing(stack))
        {
            return;
        }
        CompoundTag tag = ItemData.read(stack);
        tag.remove(BLESSING_TAG);
        tag.remove(BLESSING_ID_TAG);
        tag.remove(OWNER_TAG);
        ItemData.write(stack, tag);
        stack.remove(DataComponents.CUSTOM_MODEL_DATA);
        stack.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
        setEnchantmentTooltip(stack, true);
        stack.remove(DataComponents.CUSTOM_NAME);
    }

    private static void setEnchantmentTooltip(ItemStack stack, boolean visible)
    {
        var enchantments = stack.get(DataComponents.ENCHANTMENTS);
        if (enchantments != null) stack.set(DataComponents.ENCHANTMENTS, enchantments.withTooltip(visible));
        var stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
        if (stored != null) stack.set(DataComponents.STORED_ENCHANTMENTS, stored.withTooltip(visible));
    }

    public static boolean isWearingBlessing(LivingEntity wearer, BlessingDefinitions definition)
    {
        return !EquippedPandora.find(wearer, stack -> isBlessing(stack, definition)
                && BlessingOwners.hasUsableOwner(stack, wearer)).isEmpty();
    }

    public static boolean isWearingCurse(LivingEntity wearer, Item item)
    {
        return item != null && !EquippedPandora.find(wearer,
                stack -> stack.is(item) && !isBlessing(stack)).isEmpty();
    }

    public static List<Component> withoutBlankLines(List<Component> tooltips)
    {
        List<Component> result = new ArrayList<>();
        for (Component component : tooltips)
        {
            if (!component.getString().isEmpty())
            {
                result.add(component);
            }
        }
        return result;
    }

}
