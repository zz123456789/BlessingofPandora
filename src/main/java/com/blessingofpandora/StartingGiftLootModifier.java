package com.blessingofpandora;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.xkmc.pandora.content.base.IPandoraHolder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

/** Uses Curse of Pandora's one-time advancement reward and its existing delivery handling. */
public final class StartingGiftLootModifier extends LootModifier
{
    public static final Codec<StartingGiftLootModifier> CODEC = RecordCodecBuilder.create(
            instance -> codecStart(instance).apply(instance, StartingGiftLootModifier::new));

    public StartingGiftLootModifier(LootItemCondition[] conditions)
    {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context)
    {
        boolean necklace = BlessingOfPandoraConfig.GIVE_STARTING_NECKLACE.get();
        boolean curses = BlessingOfPandoraConfig.GIVE_STARTING_CURSES.get();
        boolean cord = necklace && BlessingOfPandoraConfig.cordEnabled() && BlessingOfPandoraConfig.GIVE_STARTING_CORD.get();
        ObjectArrayList<ItemStack> result = new ObjectArrayList<>();
        for (ItemStack stack : generatedLoot)
        {
            if (!PandoraItemUtil.isPandoraNecklace(stack))
            {
                result.add(stack);
                continue;
            }
            for (CompoundTag gift : StartingGiftContents.configure(stack.save(new CompoundTag()), necklace, curses))
            {
                ItemStack item = ItemStack.of(gift);
                if (item.isEmpty() || item.is(BlessingOfPandora.PANDORA_CORD.get())) continue;
                if (cord) addCord(item);
                result.add(item);
            }
        }
        return result;
    }

    // Use Pandora's actual capacity. Custom starter tables may leave gaps or already contain a cord.
    private static void addCord(ItemStack necklace)
    {
        if (!(necklace.getItem() instanceof IPandoraHolder holder)) return;
        holder.getCap(necklace).ifPresent(slots -> {
            var cord = BlessingOfPandora.PANDORA_CORD.get();
            int firstEmpty = -1;
            for (int i = 0; i < slots.getSlots(); i++)
            {
                ItemStack existing = slots.getStackInSlot(i);
                if (existing.is(cord)) return;
                if (firstEmpty < 0 && existing.isEmpty()) firstEmpty = i;
            }
            // An overriding tag can ban the cord. Respect that without throwing during login.
            if (firstEmpty >= 0) slots.insertItem(firstEmpty, new ItemStack(cord), false);
        });
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec()
    {
        return CODEC;
    }
}
