package com.blessingofpandora.mixin;

import dev.xkmc.pandora.content.core.PandoraCurioStacksHandler;
import dev.xkmc.pandora.content.core.PandoraDynamicStackHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

@Mixin(value = PandoraCurioStacksHandler.class, remap = false)
public abstract class PandoraCurioLayoutMixin
{
    @Shadow private IDynamicStackHandler stackHandler;

    // Pandora rebuilds its physical-holder coordinates on grow/shrink only. When
    // dirty slot modifiers sum to the same capacity, a necklace can have moved
    // while its projected slots still point at the empty previous coordinates.
    @Inject(method = "update", at = @At(value = "INVOKE",
            target = "Ldev/xkmc/pandora/content/core/PandoraCurioStacksHandler;getSlots()I"),
            locals = LocalCapture.CAPTURE_FAILHARD)
    private void blessingofpandora$remapMovedHolders(CallbackInfo ci, double baseSize, double newSize)
    {
        if (stackHandler instanceof PandoraDynamicStackHandler projected
                && newSize > 0 && newSize == projected.getSlots())
        {
            // A zero delta rebuilds CombinedStackData while retaining every
            // previous stack for Curios' normal equip/unequip comparison.
            projected.grow(0);
        }
    }
}
