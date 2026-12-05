package com.blessingofpandora;

import com.electronwill.nightconfig.core.io.ParsingException;
import com.electronwill.nightconfig.toml.TomlParser;
import com.mojang.logging.LogUtils;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLConfig;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.io.IOException;
import java.nio.file.Files;

/** Contains no maid API types so it is safe to load without the optional mod. */
public final class LoveOrbRegistration
{
    public static final String MAID_MOD_ID = "touhou_little_maid";
    private static boolean enabled;
    private static RegistryObject<Item> loveOrb;
    private static RegistryObject<Item> eternalLoveOrb;

    private LoveOrbRegistration() {}

    // The mod loader reads COMMON configs after registry events. Read only this startup option here.
    private static boolean configuredAtStartup()
    {
        var file = FMLPaths.CONFIGDIR.get().resolve(BlessingOfPandoraConfig.FILE_NAME);
        if (Files.notExists(file))
        {
            // Match the loader's first-run handling for modpacks shipping defaultconfigs.
            file = FMLPaths.GAMEDIR.get().resolve(FMLConfig.getConfigValue(FMLConfig.ConfigValue.DEFAULT_CONFIG_PATH))
                    .resolve(BlessingOfPandoraConfig.FILE_NAME);
        }
        if (!Files.isRegularFile(file)) return false;
        try (var reader = Files.newBufferedReader(file))
        {
            return Boolean.TRUE.equals(new TomlParser().parse(reader).get(BlessingOfPandoraConfig.MAID_COMPAT_KEY));
        }
        catch (IOException | ParsingException e)
        {
            LogUtils.getLogger().warn("Unable to read {} at startup. Touhou Little Maid integration is disabled.", file, e);
            return false;
        }
    }

    /** Retain the exact registry IDs and saved stack data without exposing active items. */
    private static final class DormantOrb extends Item implements ICurioItem
    {
        DormantOrb() { super(new Item.Properties().stacksTo(1)); }
        @Override public boolean isEnabled(FeatureFlagSet flags) { return false; }
        @Override public boolean canEquip(SlotContext context, ItemStack stack) { return false; }
    }

    /** Invoke before the item DeferredRegister is attached to the mod bus. */
    public static void register(DeferredRegister<Item> items)
    {
        if (loveOrb == null && ModList.get().isLoaded(MAID_MOD_ID))
        {
            enabled = configuredAtStartup();
            loveOrb = items.register("love_orb", () -> orb(Rarity.RARE));
            eternalLoveOrb = items.register("eternal_love_orb", () -> orb(Rarity.EPIC));
        }
    }

    private static Item orb(Rarity rarity)
    {
        return enabled ? new LoveOrbItem(new Item.Properties().stacksTo(1).rarity(rarity)) : new DormantOrb();
    }

    /** The only entry point that loads classes referring to the optional maid API. */
    public static void initCompat()
    {
        if (isAvailable())
        {
            com.blessingofpandora.compat.maid.LoveMaidContract.register();
            com.blessingofpandora.compat.love.LoveProgressEvents.register();
            com.blessingofpandora.compat.love.EternalLoveEffects.register();
        }
    }

    /** Item feature availability must agree on both sides before the command tree and recipes load. */
    public static boolean enabledAtStartup() { return enabled; }

    public static boolean isAvailable()
    {
        return enabled && loveOrb != null && loveOrb.isPresent();
    }

    public static ItemStack createStack()
    {
        return isAvailable() ? new ItemStack(loveOrb.get()) : ItemStack.EMPTY;
    }

    public static boolean isLoveOrb(ItemStack stack)
    {
        return isAvailable() && !stack.isEmpty() && stack.is(loveOrb.get());
    }

    public static boolean isEternal(ItemStack stack)
    {
        return enabled && eternalLoveOrb != null && eternalLoveOrb.isPresent() && stack.is(eternalLoveOrb.get());
    }
    public static boolean isLoveFamily(ItemStack stack) { return isLoveOrb(stack) || isEternal(stack); }
    public static ItemStack createEternalStack()
    {
        return enabled && eternalLoveOrb != null && eternalLoveOrb.isPresent() ? new ItemStack(eternalLoveOrb.get()) : ItemStack.EMPTY;
    }
}
