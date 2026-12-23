package com.blessingofpandora;

import com.mojang.logging.LogUtils;
import com.blessingofpandora.network.BlessingNetwork;
import com.blessingofpandora.network.ReversalStateS2CPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.core.registries.BuiltInRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import org.slf4j.Logger;

@EventBusSubscriber(modid = BlessingOfPandora.MODID)
public class BlessingReversals
{
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final ResourceLocation CURSE_OF_FLESH =
            ResourceLocation.parse("curseofpandora:curse_of_flesh");
    private static final ResourceLocation CURSE_OF_SPELL =
            ResourceLocation.parse("curseofpandora:curse_of_spell");

    public static long getExperienceProgress(Player player)
    {
        return SixthCurseProgress.get(player);
    }

    public static void resetExperienceProgress(Player player)
    {
        if (SixthCurseProgress.reset(player))
        {
            syncReversalState(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event)
    {
        Player player = event.getEntity();
        if (player.level().isClientSide)
        {
            return;
        }

        updateExperienceAbsorption(player);
        tryRandomSpellConversion(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = false)
    public static void onLightningStrike(EntityStruckByLightningEvent event)
    {
        // Let protection/resurrection listeners veto the trigger before granting a blessing.
        if (event.isCanceled() || event.getEntity().level().isClientSide)
        {
            return;
        }
        net.minecraft.core.Holder<MobEffect> effect = ReversalConfigUtil.effect(
                BlessingOfPandoraConfig.thirdEffect());
        if (event.getEntity() instanceof Player player
                && effect != null
                && player.hasEffect(effect)
                && isWearing(player, getCurse(CURSE_OF_FLESH)))
        {
            BlessingLogs.info(LOGGER, "[BlessingOfPandora] Third Curse condition met: player={}, effect={}",
                    player.getScoreboardName(), effect.value().getDescriptionId());
            convertWornCurse(
                    player, getCurse(CURSE_OF_FLESH), BlessingDefinitions.SPIRIT);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = false)
    public static void onMobKilled(LivingDeathEvent event)
    {
        if (event.isCanceled() || event.getEntity().level().isClientSide) return;
        LivingEntity killed = event.getEntity();
        if (killed.getMaxHealth() < BlessingOfPandoraConfig.fourthMaxHealth()
                || !ReversalConfigUtil.entityMatches(killed, BlessingOfPandoraConfig.fourthMob())) return;
        var requiredEffect = ReversalConfigUtil.effect(BlessingOfPandoraConfig.fourthEffect());
        if (requiredEffect == null || !killed.hasEffect(requiredEffect)) return;

        var source = event.getSource();
        // An ownerless final damage tick (e.g. burning or falling) can still award a vanilla kill.
        // Never use earlier combat credit to override another attacker or an unowned projectile.
        Player player = source.getEntity() == null && source.getDirectEntity() == null
                ? ReversalCombatCredit.player(killed.getKillCredit())
                : ReversalCombatCredit.player(source);
        if (player != null && !player.isRemoved()
                && ReversalActions.convertWornCurse(player, BlessingDefinitions.STRENGTH))
        {
            BlessingLogs.info(LOGGER, "[BlessingOfPandora] Fourth Curse condition met: player={}, mob={}, health={}, effect={}",
                    player.getScoreboardName(), killed.getType().getDescriptionId(), killed.getMaxHealth(),
                    requiredEffect.value().getDescriptionId());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = false)
    public static void onFifthMobKilled(LivingDeathEvent event)
    {
        if (!event.isCanceled() && !event.getEntity().level().isClientSide
                && ReversalConfigUtil.entityMatches(
                        event.getEntity(), BlessingOfPandoraConfig.fifthMob()))
        {
            Player player = ReversalCombatCredit.player(event.getSource());
            if (player != null)
            {
                KillReversalProgress.tryConversion(player, BlessingDefinitions.FEARLESSNESS);
            }
        }
    }

    private static void updateExperienceAbsorption(Player player)
    {
        int state = SixthCurseProgress.state(player);
        boolean changed = SixthCurseProgress.stateChanged(player, state);
        // Absorbed XP belongs to the player. Unequipping only pauses the current attempt.
        if (state != SixthCurseProgress.WEARING_CURSE
                || !ReversalPermission.isAllowed(player, BlessingDefinitions.REQUIEM)
                || !player.hasEffect(BlessingOfPandora.SOUL_SCULPTING))
        {
            if (changed) syncReversalState(player, state);
            return;
        }
        long target = BlessingOfPandoraConfig.sixthExperience();
        long progress = SixthCurseProgress.get(player);
        if (progress >= target)
        {
            if (!ReversalActions.convertWornCurse(player, BlessingDefinitions.REQUIEM) && changed)
                syncReversalState(player, state);
            return;
        }
        long before = availableExperience(player);
        int drain = ExperienceMath.drain(before, progress, target);
        if (drain == 0)
        {
            if (changed) syncReversalState(player, state);
            return;
        }
        player.giveExperiencePoints(-drain);
        long actual = Math.max(0, before - availableExperience(player));
        if (actual > 0)
        {
            long absorbed = SixthCurseProgress.add(player, actual);
            if (absorbed >= BlessingOfPandoraConfig.sixthExperience()
                    && ReversalActions.convertWornCurse(player, BlessingDefinitions.REQUIEM)) return;
        }
        if (actual > 0 || changed) syncReversalState(player);
    }

    private static long availableExperience(Player player)
    {
        return ExperienceMath.available(player.experienceLevel,
                player.experienceProgress, player.getXpNeededForNextLevel());
    }

    public static void syncReversalState(Player player)
    {
        syncReversalState(player, SixthCurseProgress.state(player));
    }

    private static void syncReversalState(Player player, int state)
    {
        if (player instanceof ServerPlayer serverPlayer)
        {
            BlessingNetwork.sendToPlayer(
                    serverPlayer,
                    new ReversalStateS2CPacket(
                            player.getUUID(),
                            ReversalPermission.states(player),
                            state,
                            SixthCurseProgress.displayValue(player, state),
                            KillReversalProgress.failures(player, BlessingDefinitions.FREEDOM),
                            KillReversalProgress.failures(player, BlessingDefinitions.FEARLESSNESS)));
        }
    }

    // One clock per wearer, not per ItemStack. The holder can rebuild its stacks
    // on any change, including when the Curse-Eater transfers an enchantment.
    private static final int SEVENTH_GRACE_TICKS = 20;
    private static final java.util.Map<Player, Integer> SEVENTH_EQUIPPED_AT = new java.util.WeakHashMap<>();

    private static void tryRandomSpellConversion(Player player)
    {
        Item curse = getCurse(CURSE_OF_SPELL);
        if (!isWearing(player, curse))
        {
            SEVENTH_EQUIPPED_AT.remove(player);
            return;
        }
        Integer equippedAt = SEVENTH_EQUIPPED_AT.get(player);
        if (equippedAt == null)
        {
            SEVENTH_EQUIPPED_AT.put(player, player.tickCount);
            return;
        }
        // The first 20 equipped ticks never roll, even at 100%. Toggling automatic
        // reversal does not count as taking off the curse.
        if (player.tickCount - equippedAt < SEVENTH_GRACE_TICKS
                || !ReversalPermission.isAllowed(player, BlessingDefinitions.LIBERATION))
        {
            return;
        }

        // Keep this second Curios read: holder callbacks may have queued an update.
        ItemStack curseStack = findWornCurseStack(player, curse);
        if (curseStack.isEmpty())
        {
            SEVENTH_EQUIPPED_AT.remove(player);
            return;
        }
        long curseCount = CurseEnchantments.count(curseStack, player.registryAccess());
        double chance = BlessingOfPandoraConfig.seventhBaseChance()
                + curseCount * BlessingOfPandoraConfig.seventhCurseBonus();
        if (player.getRandom().nextDouble() < chance
                && ReversalActions.convertWornCurse(player, BlessingDefinitions.LIBERATION))
        {
            SEVENTH_EQUIPPED_AT.remove(player);
        }
    }

    private static Item getCurse(ResourceLocation id)
    {
        return BuiltInRegistries.ITEM.getOptional(id).orElse(null);
    }

    private static boolean isWearing(Player player, Item item)
    {
        return BlessingNbt.isWearingCurse(player, item);
    }

    public static ItemStack findWornCurseStack(Player player, Item item)
    {
        if (item == null)
        {
            return ItemStack.EMPTY;
        }
        return EquippedPandora.find(player, stack -> stack.is(item) && !BlessingNbt.isBlessing(stack));
    }

    private static void convertWornCurse(Player player, Item curse, BlessingDefinitions blessing)
    {
        ReversalActions.convertWornCurse(player, blessing);
    }
}
