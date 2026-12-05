package com.blessingofpandora.mixin;

import com.blessingofpandora.compat.love.EternalLoveFlight;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.extensions.IPlayerExtension;
import org.spongepowered.asm.mixin.Mixin;

/** Include the independent lease in NeoForge's common flight authority, including tick checks. */
@Mixin(Player.class)
public abstract class EternalLoveFlightPlayerMixin implements IPlayerExtension
{
    @Override
    public boolean mayFly()
    {
        return IPlayerExtension.super.mayFly()
                || EternalLoveFlight.allowed(((Player) (Object) this).getAbilities());
    }
}
