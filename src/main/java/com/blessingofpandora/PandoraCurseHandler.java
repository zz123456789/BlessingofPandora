package com.blessingofpandora;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.Mth;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = BlessingOfPandora.MODID)
public final class PandoraCurseHandler
{
    private static final UUID MAX_HEALTH_MODIFIER =
            UUID.fromString("b1e55b1e-4d52-4a54-9e1e-000000000002");
    private static final double MAX_HEALTH_PER_ITEM = -2.0;
    private static final String ENCHANTMENT_ID = "blessingofpandora:pandora_curse";

    private PandoraCurseHandler()
    {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event)
    {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide)
        {
            return;
        }

        Player player = event.player;
        int count = countPandoraCurseItems(player);
        applyMaxHealthModifier(player, count);
        if (!LOADED_HEALTH.isEmpty()) finishHealthLoad(player);

        // A cord can lose a health bead without changing the curse count. Check the
        // final cap after equipment and login restoration, even on a modifier cache hit.
        if (count > 0)
        {
            float cap = player.getMaxHealth();
            if (player.getHealth() > cap && player.isAlive()) player.setHealth(cap);
        }
    }

    private record LoadedHealth(float saved, float clamped) {}
    private static final java.util.Map<Player, LoadedHealth> LOADED_HEALTH = new java.util.WeakHashMap<>();

    // Curios has not applied transient cord attributes at vanilla's first setHealth.
    // Do not access equipment, change effects or send packets during NBT loading.
    public static void beforeHealthLoad(ServerPlayer player, float saved)
    {
        LOADED_HEALTH.remove(player);
        float cap = player.getMaxHealth();
        if (player.tickCount == 0 && Float.isFinite(saved) && saved > cap && cap > 0)
            LOADED_HEALTH.put(player, new LoadedHealth(saved, cap));
    }

    private static void finishHealthLoad(Player player)
    {
        LoadedHealth pending = LOADED_HEALTH.remove(player);
        if (pending == null || !player.isAlive() || player.getHealth() != pending.clamped()
                || !BlessingOfPandoraConfig.cordEnabled()) return;
        float restored = Math.min(pending.saved(), player.getMaxHealth());
        if (restored <= pending.clamped()) return;
        var bead = BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.ResourceLocation.parse(
                "curseofpandora:charm_of_health")).orElse(null);
        if (bead != null && WornPandoraSlot.find(player, item -> PandoraCordEffects.contains(item, bead)) != null)
            player.setHealth(restored);
    }

    private static int countPandoraCurseItems(Player player)
    {
        var worn = new WornCurses(BlessingOfPandora.PANDORA_CURSE.get());
        worn.count(player.getMainHandItem());
        worn.count(player.getOffhandItem());
        for (ItemStack stack : player.getArmorSlots()) worn.count(stack);
        var inventory = CuriosApi.getCuriosInventory(player).orElse(null);
        if (inventory != null)
        {
            for (ICurioStacksHandler handler : inventory.getCurios().values())
            {
                // The projected Pandora slots already contain all worn necklace and bracelet contents.
                IDynamicStackHandler stacks = handler.getStacks();
                for (int i = 0; i < stacks.getSlots(); i++) worn.visit(stacks.getStackInSlot(i));
            }
        }
        if (worn.limited) CordSelection.applyLimited(player, worn.selection);
        return worn.total;
    }

    private static final class WornCurses
    {
        private final Enchantment curse;
        private CordSelection selection;
        private final boolean limited = BlessingOfPandoraConfig.maxSameOrbCount() > 0;
        private int total;

        private WornCurses(Enchantment curse) { this.curse = curse; }

        private void count(ItemStack stack)
        {
            // Query dynamic item providers every tick, including unmodified stacks.
            if (!stack.isEmpty() && EnchantmentHelper.getItemEnchantmentLevel(curse, stack) > 0) total++;
        }

        private void visit(ItemStack stack)
        {
            count(stack);
            if (!PandoraCordContents.isCord(stack) || !BlessingOfPandoraConfig.cordEnabled()) return;
            if (limited && selection == null) selection = new CordSelection();
            for (ItemStack bead : PandoraCordContents.decoded(stack))
            {
                if (bead.getCount() != 1) continue;
                // With no cap only a cursed bead can affect this scan. Keep the dynamic
                // enchantment query but avoid resolving the item capability for every empty result.
                if (!limited)
                {
                    if (EnchantmentHelper.getItemEnchantmentLevel(curse, bead) > 0
                            && PandoraCordContents.accepts(bead)) total++;
                }
                else if (PandoraCordContents.accepts(bead) && selection.admit(bead)) count(bead);
            }
        }
    }

    /** Default Forge NBT semantics, without reparsing every enchantment ID into a ResourceLocation. */
    public static int storedEnchantmentLevel(ItemStack stack)
    {
        if (stack.isEmpty() || !stack.hasTag() || !stack.getTag().contains("Enchantments", 9)) return 0;
        ListTag enchantments = stack.getEnchantmentTags();
        for (int i = 0; i < enchantments.size(); i++)
        {
            var entry = enchantments.getCompound(i);
            // As in vanilla, use the first matching entry, including zero-level entries.
            if (ENCHANTMENT_ID.equals(entry.getString("id"))) return Mth.clamp(entry.getInt("lvl"), 0, 255);
        }
        return 0;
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
        if (existing != null && existing.getAmount() == amount)
        {
            return;
        }
        if (existing != null)
        {
            maxHealth.removeModifier(MAX_HEALTH_MODIFIER);
        }
        if (amount != 0.0)
        {
            maxHealth.addTransientModifier(new AttributeModifier(
                    MAX_HEALTH_MODIFIER,
                    "blessingofpandora:pandora_curse_max_health",
                    amount,
                    AttributeModifier.Operation.ADDITION));
        }
    }
}
