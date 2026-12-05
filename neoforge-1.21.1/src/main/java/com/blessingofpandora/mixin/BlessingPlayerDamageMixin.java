package com.blessingofpandora.mixin;

import com.blessingofpandora.BlessingBenefits;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.neoforged.neoforge.common.damagesource.DamageContainer;

@Mixin(Player.class)
public abstract class BlessingPlayerDamageMixin
{
    // Player overrides actuallyHurt; preserve the same stages as the living-entity path.
    @Redirect(method = "actuallyHurt", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/neoforged/neoforge/common/damagesource/DamageContainer;getNewDamage()F"))
    private float blessingofpandora$attackDamage(DamageContainer container, DamageSource source, float originalAmount)
    {
        float damage = BlessingBenefits.modifyDamage((Player) (Object) this, source, container.getNewDamage());
        container.setNewDamage(damage);
        return damage;
    }

    @Redirect(method = "actuallyHurt", at = @At(value = "INVOKE", ordinal = 3,
            target = "Lnet/neoforged/neoforge/common/damagesource/DamageContainer;getNewDamage()F"))
    private float blessingofpandora$healthDamage(DamageContainer container, DamageSource source, float originalAmount)
    {
        float damage = BlessingBenefits.finalizeDamage((Player) (Object) this, source, container.getNewDamage());
        container.setNewDamage(damage);
        return damage;
    }
}
