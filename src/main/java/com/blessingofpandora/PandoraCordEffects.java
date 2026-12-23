package com.blessingofpandora;

import dev.xkmc.curseofpandora.init.registrate.CoPItems;
import dev.xkmc.l2complements.content.feature.EntityFeature;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import dev.xkmc.curseofpandora.content.complex.ITokenProviderItem;

/** Attribute modifiers come from each curio. Pandora's immunity predicates also need to see the strand. */
final class PandoraCordEffects
{
    private PandoraCordEffects() {}

    static void register()
    {
        EntityFeature.STABLE_BODY.add(e -> wearing(e, CoPItems.STABLE_BODY.get()));
        EntityFeature.PROJECTILE_REJECT.add(e -> wearing(e, CoPItems.PROJECTILE_REJECT.get()));
        EntityFeature.EXPLOSION_REJECT.add(e -> wearing(e, CoPItems.EXPLOSION_REJECT.get()));
        EntityFeature.FIRE_REJECT.add(e -> wearing(e, CoPItems.FIRE_REJECT.get()));
        EntityFeature.ENVIRONMENTAL_REJECT.add(e -> wearing(e, CoPItems.ENVIRONMENTAL_REJECT.get()));
        EntityFeature.MAGIC_REJECT.add(e -> wearing(e, CoPItems.MAGIC_REJECT.get()));
        EntityFeature.OWNER_PROTECTION.add(e -> wearing(e, CoPItems.OWNER_PROTECTION.get()));
    }

    private static boolean wearing(LivingEntity entity, Item item)
    {
        if (!(entity instanceof Player player) || player.isSpectator() || !player.isAlive()) return false;
        return WornPandoraSlot.find(player, stack -> contains(stack, item)) != null;
    }

    static boolean contains(ItemStack cord, Item item)
    {
        if (!PandoraCordContents.isCord(cord) || !BlessingOfPandoraConfig.cordEnabled()) return false;
        for (int i = 0; i < PandoraCordContents.SIZE; i++)
        {
            if (PandoraCordContents.itemAt(cord, i) != item) continue;
            ItemStack bead = PandoraCordContents.get(cord, i);
            if (bead.getCount() == 1 && PandoraCordContents.accepts(bead)) return true;
        }
        return false;
    }

    static boolean isEaterOrStrand(ItemStack stack)
    {
        Item eater = BlessingOfPandora.CURSE_EATER_ORB.get();
        return stack.is(eater) || contains(stack, eater);
    }

    static void tick(SlotContext context, ItemStack cord)
    {
        // Passive orbs need no per-tick callbacks. Do not deserialize them just to check the type.
        if (!cord.hasTag()) return;
        for (int i = 0; i < PandoraCordContents.SIZE; i++)
        {
            Item item = PandoraCordContents.itemAt(cord, i);
            if (item != CoPItems.FIRE_REJECT.get() && !(item instanceof CurseEaterOrbItem)
                    && !(item instanceof ITokenProviderItem<?>)) continue;
            if (item instanceof CurseEaterOrbItem && !CurseEaterOrbItem.due(context)) continue;
            ItemStack bead = PandoraCordContents.get(cord, i);
            if (bead.getCount() != 1 || !PandoraCordContents.accepts(bead)) continue;
            tickBead(context, bead);
        }
    }

    static boolean needsTick(ItemStack bead)
    {
        Item item = bead.getItem();
        return item == CoPItems.FIRE_REJECT.get() || item instanceof CurseEaterOrbItem
                || item instanceof ITokenProviderItem<?>;
    }

    static void tickBead(SlotContext context, ItemStack bead)
    {
        Item item = bead.getItem();
        if (item instanceof CurseEaterOrbItem eater) eater.curioTick(context, bead);
        else if (item == CoPItems.FIRE_REJECT.get()) CoPItems.FIRE_REJECT.get().curioTick(context, bead);
        else if (item instanceof ITokenProviderItem<?> token) token.curioTick(context, bead);
    }
}
