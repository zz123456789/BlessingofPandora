package com.blessingofpandora;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import net.minecraft.resources.ResourceLocation;

@EventBusSubscriber(modid = BlessingOfPandora.MODID)
public final class SoulSculptingHandler
{
    private static final int EFFECT_TICKS = 100;
    private static final int RENEW_AT_TICKS = 20;
    private static final ResourceLocation MAX_HEALTH_MODIFIER =
            ResourceLocation.fromNamespaceAndPath(BlessingOfPandora.MODID, "modifier/" + "b1e55b1e-4d52-4a54-9e1e-000000000003");
    private static final ResourceLocation DAMAGE_TAKEN_MODIFIER =
            ResourceLocation.fromNamespaceAndPath(BlessingOfPandora.MODID, "modifier/" + "b1e55b1e-4d52-4a54-9e1e-000000000004");

    private SoulSculptingHandler()
    {
    }

    @SubscribeEvent
    public static void onLivingTick(EntityTickEvent.Pre event)
    {
        if (!(event.getEntity() instanceof LivingEntity entity)) return;
        if (entity.level().isClientSide)
        {
            return;
        }

        refresh(entity, true);
    }

    /** Restore local attributes before vanilla clamps Health; the player connection is not ready. */
    public static void restoreLoadedAttributes(LivingEntity entity)
    {
        if (entity.level().isClientSide) return;
        // Effect mutations can send packets. Normal ticks own their add/remove/renew lifecycle.
        boolean active = entity.hasEffect(BlessingOfPandora.SOUL_SCULPTING)
                && hasEnoughOtherEffects(entity, true);
        updateAttributeModifiers(entity, active, false);
    }

    private static void refresh(LivingEntity entity, boolean clampHealth)
    {
        Holder<MobEffect> soulSculpting =
                BlessingOfPandora.SOUL_SCULPTING;
        MobEffectInstance current =
                entity.getEffect(soulSculpting);
        if (!hasEnoughOtherEffects(entity, current != null))
        {
            if (current != null)
            {
                entity.removeEffect(soulSculpting);
            }
            updateAttributeModifiers(entity, entity.hasEffect(BlessingOfPandora.SOUL_SCULPTING), clampHealth);
            return;
        }

        if (current == null || !current.isInfiniteDuration() && current.getDuration() <= RENEW_AT_TICKS)
        {
            // Updating the same effect preserves continuous application. Renewal
            // is infrequent; the ten-effect condition is still checked every tick.
            entity.addEffect(new MobEffectInstance(
                    soulSculpting,
                    EFFECT_TICKS,
                    0,
                    false,
                    true,
                    true));
        }
        updateAttributeModifiers(entity, entity.hasEffect(BlessingOfPandora.SOUL_SCULPTING), clampHealth);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent.Pre event)
    {
        if (event.getEntity().level().isClientSide)
        {
            return;
        }

        LivingEntity entity = event.getEntity();
        if (!entity.hasEffect(BlessingOfPandora.SOUL_SCULPTING))
        {
            return;
        }

        AttributeInstance damageTaken =
                entity.getAttribute(
                        BlessingOfPandora.SOUL_DAMAGE_TAKEN);
        if (damageTaken == null)
        {
            return;
        }

        double multiplier = damageTaken.getValue();
        if (multiplier != 1.0)
        {
            event.setNewDamage(
                    (float) (event.getNewDamage() * multiplier));
        }
    }

    private static boolean hasEnoughOtherEffects(LivingEntity entity, boolean hasSoulSculpting)
    {
        // Active effects are keyed by type: amplifier upgrades never add a kind.
        return entity.getActiveEffects().size() - (hasSoulSculpting ? 1 : 0) >= 10;
    }

    private static void updateAttributeModifiers(LivingEntity entity, boolean active, boolean clampHealth)
    {
        boolean changed = applyMaxHealthModifier(entity, active);
        applyDamageTakenModifier(entity, active);
        if (changed && clampHealth && entity.getHealth() > entity.getMaxHealth())
            entity.setHealth(entity.getMaxHealth());
    }

    private static boolean applyMaxHealthModifier(
            LivingEntity entity, boolean active)
    {
        if (!active && !entity.getAttributes().hasModifier(Attributes.MAX_HEALTH, MAX_HEALTH_MODIFIER)) return false;
        AttributeInstance attribute =
                entity.getAttribute(Attributes.MAX_HEALTH);
        if (attribute != null)
        {
            return applyTransientModifier(
                    attribute,
                    MAX_HEALTH_MODIFIER,
                    "blessingofpandora:soul_sculpting_max_health",
                    0.2,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL,
                    active);
        }
        return false;
    }

    private static void applyDamageTakenModifier(
            LivingEntity entity, boolean active)
    {
        if (!active && !entity.getAttributes().hasModifier(
                BlessingOfPandora.SOUL_DAMAGE_TAKEN, DAMAGE_TAKEN_MODIFIER)) return;
        AttributeInstance attribute = entity.getAttribute(
                BlessingOfPandora.SOUL_DAMAGE_TAKEN);
        if (attribute != null)
        {
            applyTransientModifier(
                    attribute,
                    DAMAGE_TAKEN_MODIFIER,
                    "blessingofpandora:soul_sculpting_damage_taken",
                    0.2,
                    AttributeModifier.Operation.ADD_VALUE,
                    active);
        }
    }

    private static boolean applyTransientModifier(
            AttributeInstance attribute,
            ResourceLocation modifierId,
            String name,
            double amount,
            AttributeModifier.Operation operation,
            boolean active)
    {
        AttributeModifier existing =
                attribute.getModifier(modifierId);
        if (!active)
        {
            if (existing != null)
            {
                attribute.removeModifier(modifierId);
            }
            return existing != null;
        }
        if (existing != null && existing.amount() == amount)
        {
            return false;
        }
        if (existing != null)
        {
            attribute.removeModifier(modifierId);
        }
        attribute.addTransientModifier(
                new AttributeModifier(modifierId, amount,
                        operation));
        return true;
    }
}
