package com.blessingofpandora;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.xkmc.curseofpandora.init.loot.LuckAppendTableLootModifier;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/** Scales only this mod's chest rolls. Pandora still handles luck, rounding and its own roll cap. */
public final class OrbLootModifier extends LootModifier
{
    public static final MapCodec<OrbLootModifier> CODEC = RecordCodecBuilder.mapCodec(instance ->
            codecStart(instance).and(instance.group(
                    Codec.DOUBLE.fieldOf("chance").forGetter((OrbLootModifier m) -> m.chance),
                    Codec.DOUBLE.fieldOf("bonus").forGetter((OrbLootModifier m) -> m.bonus),
                    ResourceLocation.CODEC.fieldOf("table").forGetter((OrbLootModifier m) -> m.table)
            )).apply(instance, OrbLootModifier::new));

    private final double chance;
    private final double bonus;
    private final ResourceLocation table;

    // Cache the upstream modifier across rolls, including after a config reload.
    private record Rolls(double multiplier, LuckAppendTableLootModifier modifier) {}
    private volatile Rolls cached;

    private OrbLootModifier(LootItemCondition[] conditions, double chance, double bonus, ResourceLocation table)
    {
        super(conditions);
        this.chance = chance;
        this.bonus = bonus;
        this.table = table;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context)
    {
        double multiplier = BlessingOfPandoraConfig.orbLootMultiplier();
        if (multiplier == 0.0) return generatedLoot;
        Rolls rolls = cached;
        if (rolls == null || rolls.multiplier() != multiplier)
        {
            // The outer modifier already tested the chest conditions exactly once.
            rolls = new Rolls(multiplier, new LuckAppendTableLootModifier(
                    chance * multiplier, bonus * multiplier, net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, table)));
            cached = rolls;
        }
        return rolls.modifier().apply(generatedLoot, context);
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec()
    {
        return CODEC;
    }
}
