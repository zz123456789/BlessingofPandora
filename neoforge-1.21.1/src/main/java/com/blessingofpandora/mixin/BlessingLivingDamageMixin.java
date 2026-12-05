package com.blessingofpandora.mixin;

import com.blessingofpandora.BlessingBenefits;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.neoforged.neoforge.common.damagesource.DamageContainer;

@Mixin(LivingEntity.class)
public abstract class BlessingLivingDamageMixin
{
    // NeoForge owns the current damage in a container. Apply attack bonuses after
    // shield/iframe handling and before the first armor reduction reads that value.
    @Redirect(method = "actuallyHurt", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/neoforged/neoforge/common/damagesource/DamageContainer;getNewDamage()F"))
    private float blessingofpandora$attackDamage(DamageContainer container, DamageSource source, float originalAmount)
    {
        float damage = BlessingBenefits.modifyDamage((LivingEntity) (Object) this, source, container.getNewDamage());
        container.setNewDamage(damage);
        return damage;
    }

    // The fourth read commits health damage, after NeoForge/L2 listeners and absorption.
    // Updating the container also keeps onDamageTaken and LivingDamageEvent.Post consistent.
    @Redirect(method = "actuallyHurt", at = @At(value = "INVOKE", ordinal = 3,
            target = "Lnet/neoforged/neoforge/common/damagesource/DamageContainer;getNewDamage()F"))
    private float blessingofpandora$healthDamage(DamageContainer container, DamageSource source, float originalAmount)
    {
        float damage = BlessingBenefits.finalizeDamage((LivingEntity) (Object) this, source, container.getNewDamage());
        container.setNewDamage(damage);
        return damage;
    }
}
