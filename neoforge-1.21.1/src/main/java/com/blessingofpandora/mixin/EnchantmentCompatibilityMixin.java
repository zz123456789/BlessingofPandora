package com.blessingofpandora.mixin;

import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.core.Holder;
import net.minecraft.tags.EnchantmentTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Enchantment.class)
public class EnchantmentCompatibilityMixin
{
    @Inject(method = "areCompatible", at = @At("HEAD"), cancellable = true)
    private static void blessingofpandora$allowCurseCombinations(
            Holder<Enchantment> current, Holder<Enchantment> other, CallbackInfoReturnable<Boolean> cir)
    {
        if (!current.equals(other) && current.is(EnchantmentTags.CURSE) && other.is(EnchantmentTags.CURSE))
        {
            cir.setReturnValue(true);
        }
    }
}
