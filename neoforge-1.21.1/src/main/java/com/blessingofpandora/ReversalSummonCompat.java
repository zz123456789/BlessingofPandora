package com.blessingofpandora;

import net.minecraft.world.entity.Entity;
import net.neoforged.fml.ModList;
import java.util.UUID;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

/** Optional integrations load their typed APIs only when the owning mod is installed. */
final class ReversalSummonCompat {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static volatile boolean ironEnabled = ModList.get().isLoaded("irons_spellbooks");
    private static volatile boolean arsEnabled = ModList.get().isLoaded("ars_nouveau");
    private ReversalSummonCompat() {}

    static Entity owner(Entity entity) {
        if (entity == null) return null;
        if (ironEnabled) {
            try {
                Entity owner = Iron.owner(entity);
                if (owner != null) return owner;
            } catch (RuntimeException | LinkageError failure) {
                ironEnabled = false;
                LOGGER.warn("[BlessingOfPandora] Disabling unavailable Iron's Spells ownership API", failure);
            }
        }
        if (arsEnabled) {
            try {
                return Ars.owner(entity);
            } catch (RuntimeException | LinkageError failure) {
                arsEnabled = false;
                LOGGER.warn("[BlessingOfPandora] Disabling unavailable Ars Nouveau ownership API", failure);
            }
        }
        return null;
    }

    static UUID ownerUuid(Entity entity) {
        if (entity != null && arsEnabled) {
            try {
                return Ars.ownerUuid(entity);
            } catch (RuntimeException | LinkageError failure) {
                arsEnabled = false;
                LOGGER.warn("[BlessingOfPandora] Disabling unavailable Ars Nouveau ownership API", failure);
            }
        }
        return null;
    }

    private static final class Iron {
        static Entity owner(Entity entity) {
            return entity instanceof io.redspace.ironsspellbooks.entity.mobs.IMagicSummon summon
                    ? summon.getSummoner() : null;
        }
    }

    private static final class Ars {
        static Entity owner(Entity entity) {
            return entity instanceof com.hollingsworth.arsnouveau.api.familiar.IFamiliar familiar
                    ? familiar.getOwner() : null;
        }
        static UUID ownerUuid(Entity entity) {
            return entity instanceof com.hollingsworth.arsnouveau.api.familiar.IFamiliar familiar
                    ? familiar.getOwnerID() : null;
        }
    }
}
