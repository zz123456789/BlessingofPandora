package com.blessingofpandora;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.DeferredHolder;

import com.blessingofpandora.network.BlessingNetwork;

@Mod(BlessingOfPandora.MODID)
public class BlessingOfPandora
{
    public static final String MODID = "blessingofpandora";

    public static final DeferredRegister<com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, MODID);
    public static final DeferredHolder<com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier>, com.mojang.serialization.MapCodec<StartingGiftLootModifier>> STARTING_GIFT =
            LOOT_MODIFIERS.register("starting_gift", () -> StartingGiftLootModifier.CODEC);
    public static final DeferredHolder<com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier>, com.mojang.serialization.MapCodec<OrbLootModifier>> ORB_LOOT =
            LOOT_MODIFIERS.register("orb_loot", () -> OrbLootModifier.CODEC);

    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, MODID);
    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(Registries.ATTRIBUTE, MODID);
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredHolder<Attribute, Attribute> CURSED_TO_BLESSED =
            ATTRIBUTES.register("cursed_to_blessed",
                    () -> new RangedAttribute(
                            "attribute.name.blessingofpandora.cursed_to_blessed",
                            0.0, 0.0, 7.0).setSyncable(true));
    public static final DeferredHolder<Attribute, Attribute> STRONG =
            ATTRIBUTES.register("strong",
                    () -> new RangedAttribute(
                            "attribute.name.blessingofpandora.strong",
                            0.0, 0.0, 1024.0).setSyncable(true));
    public static final DeferredHolder<Attribute, Attribute> SOUL_DAMAGE_TAKEN =
            ATTRIBUTES.register("soul_sculpting_damage_taken",
                    () -> new RangedAttribute(
                            "attribute.name.blessingofpandora.soul_sculpting_damage_taken",
                            1.0, 0.0, 1024.0).setSyncable(true));
    public static final DeferredHolder<MobEffect, MobEffect> SOUL_SCULPTING =
            MOB_EFFECTS.register("soul_sculpting",
                    () -> new SoulSculptingEffect(MobEffectCategory.BENEFICIAL, 0x88E8FF));
    public static final ResourceKey<Enchantment> PANDORA_CURSE = ResourceKey.create(
            Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(MODID, "pandora_curse"));
    public static final DeferredHolder<Item, Item> REVERSAL_CONTROL =
            ITEMS.register("reversal_control",
                    () -> new ReversalControlItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> CURSE_EATER_ORB =
            ITEMS.register("curse_eater_orb", CurseEaterOrbItem::new);
    public static final DeferredHolder<Item, Item> PANDORA_CORD =
            ITEMS.register("pandora_cord", PandoraCordItem::new);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredHolder<MenuType<?>, MenuType<PandoraCordMenu>> CORD_MENU =
            MENUS.register("pandora_cord", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(PandoraCordMenu::new));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB =
            CREATIVE_MODE_TABS.register("blessing_of_pandora", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.blessing_of_pandora"))
                    .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
                    .icon(() -> BlessingNbt.createStack(BlessingDefinitions.FREEDOM))
                    .displayItems((parameters, output) -> {
                        for (BlessingDefinitions definition : BlessingDefinitions.values())
                        {
                            ItemStack stack = BlessingNbt.createStack(definition);
                            if (!stack.isEmpty())
                            {
                                output.accept(stack);
                            }
                        }
                        output.accept(new ItemStack(REVERSAL_CONTROL.get()));
                        output.accept(CURSE_EATER_ORB.get());
                        output.accept(EnchantedBookItem.createForEnchantment(
                                new EnchantmentInstance(parameters.holders().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(PANDORA_CURSE), 1)));
                    })
                    .build());

    public BlessingOfPandora(IEventBus modEventBus, ModContainer container)
    {
        container.registerConfig(
                ModConfig.Type.COMMON,
                BlessingOfPandoraConfig.SPEC,
                BlessingOfPandoraConfig.FILE_NAME);

        LOOT_MODIFIERS.register(modEventBus);
        MOB_EFFECTS.register(modEventBus);
        ATTRIBUTES.register(modEventBus);
        ITEMS.register(modEventBus);
        MENUS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
        modEventBus.addListener(BlessingOfPandora::commonSetup);
        modEventBus.addListener(BlessingNetwork::register);
        modEventBus.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, BlessingCurioCapability::register);
        modEventBus.addListener(BlessingOfPandora::modifyAttributes);
    }

    private static void commonSetup(FMLCommonSetupEvent event)
    {
        BlessingCurio.registerAll();
        event.enqueueWork(PandoraCordEffects::register);
    }

    private static void modifyAttributes(EntityAttributeModificationEvent event)
    {
        event.add(EntityType.PLAYER, CURSED_TO_BLESSED);
        for (EntityType<? extends LivingEntity> entityType : event.getTypes())
        {
            event.add(entityType, STRONG);
            event.add(entityType, SOUL_DAMAGE_TAKEN);
        }
    }
}
