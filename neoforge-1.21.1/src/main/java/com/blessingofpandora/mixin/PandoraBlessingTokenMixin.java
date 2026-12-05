package com.blessingofpandora.mixin;

import com.blessingofpandora.BlessingNbt;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.xkmc.curseofpandora.content.complex.ITokenProviderItem;
import dev.xkmc.curseofpandora.event.PandoraEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.theillusivec4.curios.api.SlotResult;

/** Pandora 3 also updates tokens directly, bypassing the Curios capability adapter. */
@Mixin(value = PandoraEvents.class, remap = false)
public abstract class PandoraBlessingTokenMixin
{
    @WrapOperation(method = "onPlayerTick", at = @At(value = "INVOKE", ordinal = 0,
            target = "Ldev/xkmc/curseofpandora/content/complex/ITokenProviderItem;tickToken(Lnet/minecraft/world/entity/player/Player;)V"))
    private static void blessingofpandora$directCurseToken(ITokenProviderItem<?> item, Player player,
            Operation<Void> original, @Local SlotResult slot)
    {
        // A foreign owner's blessing remains inactive, rather than turning into a curse.
        // Positive effects still perform their separate owner check in BlessingBenefits/Curio.
        if (!BlessingNbt.isBlessing(slot.stack())) original.call(item, player);
    }

    @WrapOperation(method = "onPlayerTick", at = @At(value = "INVOKE", ordinal = 1,
            target = "Ldev/xkmc/curseofpandora/content/complex/ITokenProviderItem;tickToken(Lnet/minecraft/world/entity/player/Player;)V"))
    private static void blessingofpandora$nestedCurseToken(ITokenProviderItem<?> item, Player player,
            Operation<Void> original, @Local ItemStack inner)
    {
        if (!BlessingNbt.isBlessing(inner)) original.call(item, player);
    }
}
