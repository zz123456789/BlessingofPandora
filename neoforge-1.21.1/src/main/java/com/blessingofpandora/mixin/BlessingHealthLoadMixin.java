package com.blessingofpandora.mixin;

import com.blessingofpandora.PandoraCurseHandler;
import net.minecraft.server.level.ServerPlayer;
import com.blessingofpandora.SoulSculptingHandler;
import com.blessingofpandora.StrongAttributeHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Restore only validated local bonuses, including saves written before this fix. */
@Mixin(LivingEntity.class)
public abstract class BlessingHealthLoadMixin
{
    @Inject(method = "readAdditionalSaveData", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V"))
    private void blessingofpandora$restoreHealthBonusesBeforeClamp(CompoundTag tag, CallbackInfo ci)
    {
        LivingEntity entity = (LivingEntity)(Object)this;
        // A pre-1.8.0 save made mid-flight can still have a temporary NoGravity flag.
        if (entity instanceof TamableAnimal && entity.isNoGravity())
        {
            CompoundTag data = entity.getPersistentData();
            String key = "blessingofpandora:eternal_previous_gravity";
            if (data.contains(key, Tag.TAG_BYTE))
            {
                entity.setNoGravity(data.getBoolean(key));
                data.remove(key);
            }
        }
        // Both source attributes and active effects are loaded before this call.
        // Keep bonuses transient so removed conditions cannot persist as stale buffs.
        StrongAttributeHandler.restoreLoadedAttributes(entity);
        SoulSculptingHandler.restoreLoadedAttributes(entity);
        if (entity instanceof ServerPlayer player)
            PandoraCurseHandler.beforeHealthLoad(player, tag.getFloat("Health"));
    }
}
