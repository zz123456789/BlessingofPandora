package com.blessingofpandora.compat.love;

import com.blessingofpandora.*;
import dev.xkmc.curseofpandora.content.complex.AttrAdder;
import dev.xkmc.curseofpandora.content.complex.ISlotAdderItem;
import dev.xkmc.curseofpandora.content.pandora.AttributeItem;
import dev.xkmc.curseofpandora.content.pandora.StabilityCharm;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.bus.api.EventPriority;
import net.minecraft.core.registries.BuiltInRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotAttribute;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.event.CurioChangeEvent;

import java.nio.charset.StandardCharsets;
import java.util.*;

/** Server-only, read-only equipment sharing. No virtual player, copied inventory or reflected calls. */
public final class LoveSharing
{
    public static final String SLOT = "pandora";
    private static final ResourceLocation MAID_ID = ResourceLocation.parse("touhou_little_maid:maid");
    private static final Map<UUID, Snapshot> OWNERS = new HashMap<>();
    private static final Map<LivingEntity, MaidState> MAIDS = new WeakHashMap<>();
    private static final Set<UUID> DIRTY = new HashSet<>();
    private static EntityType<?> maidType;
    private static boolean registered;
    private static volatile int configRevision;

    private record Bonus(Holder<Attribute> attribute, AttributeModifier modifier) {}
    private record ModifierKey(Holder<Attribute> attribute, ResourceLocation uuid) {}
    private record Snapshot(ServerPlayer owner, List<ItemStack> stacks, Set<String> items,
                            int blessings, List<Bonus> bonuses, int enchantments, int configRevision) {}
    private static final class MaidState
    {
        Snapshot snapshot;
        final Map<ModifierKey, AttributeModifier> applied = new HashMap<>();
    }

    private LoveSharing() {}

    public static void invalidateConfig() { configRevision++; }

    public static void register()
    {
        if (registered || !LoveOrbRegistration.isAvailable()) return;
        registered = true;
        maidType = BuiltInRegistries.ENTITY_TYPE.get(MAID_ID);
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(LoveSharing::onPlayerTick);
        // Set up the shared blessing mask before BlessingBenefits' LOWEST tick listener.
        bus.addListener(EventPriority.LOW, LoveSharing::onLivingTick);
        bus.addListener(LoveSharing::onCurioChange);
        bus.addListener(LoveSharing::onLogout);
        bus.addListener(LoveSharing::onDeath);
        bus.addListener(LoveSharing::onClone);
        bus.addListener(LoveSharing::onEntityLeave);
        bus.addListener(LoveSharing::onServerStopped);
        LovePandoraEffects.register();
    }

    public static void modifyAttributes(EntityAttributeModificationEvent event)
    {
        if (!LoveOrbRegistration.isAvailable()) return;
        for (EntityType<? extends LivingEntity> type : event.getTypes())
        {
            if (!MAID_ID.equals(BuiltInRegistries.ENTITY_TYPE.getKey(type))) continue;
            for (var entry : BuiltInRegistries.ATTRIBUTE.entrySet())
            {
                ResourceLocation id = entry.getKey().location();
                // These are the attributes used by the audited Pandora charms. Default
                // suppliers are added once, never as a per-tick dynamic attribute registry.
                if (id.getNamespace().equals("curseofpandora") || id.getNamespace().equals("l2damagetracker")
                        || id.toString().equals("minecraft:generic.attack_speed")
                        || id.toString().equals("minecraft:generic.luck")
                        || id.toString().equals("minecraft:player.entity_interaction_range")
                        || id.toString().equals("minecraft:player.block_interaction_range"))
                {
                    if (!event.has(type, BuiltInRegistries.ATTRIBUTE.wrapAsHolder(entry.getValue()))) event.add(type, BuiltInRegistries.ATTRIBUTE.wrapAsHolder(entry.getValue()));
                }
            }
        }
    }

    /** At most one inventory pass per owner, never one pass per maid or damage event. */
    public static void refresh(ServerPlayer player)
    {
        if (LoveOrbRegistration.isAvailable()) LoveProgressEvents.prepareInventory(player);
        if (!LoveOrbRegistration.isAvailable() || !player.isAlive() || player.isRemoved())
        {
            logout(player);
            return;
        }
        var inventory = CuriosApi.getCuriosInventory(player).orElse(null);
        // Pandora 1.21 stores interior charms in item components, not inherited Curios slots.
        // Preserve empty positions so duplicate attribute charms keep stable source identifiers.
        List<ItemStack> next = new ArrayList<>();
        if (inventory != null)
        {
            for (var entry : inventory.getCurios().entrySet())
            {
                var slots = entry.getValue().getStacks();
                for (int i = 0; i < slots.getSlots(); i++)
                {
                    ItemStack stack = slots.getStackInSlot(i);
                    if (SLOT.equals(entry.getKey())) next.add(stack);
                    if (stack.getItem() instanceof dev.xkmc.pandora.content.base.IPandoraHolder holder)
                    {
                        var contents = holder.getCap(stack).orElse(null);
                        if (contents != null) for (int j = 0; j < contents.getSlots(); j++)
                            next.add(contents.getStackInSlot(j));
                    }
                }
            }
        }
        boolean linked = false;
        for (ItemStack stack : next)
            if (LoveProgressEvents.canUse(player, stack)) { linked = true; break; }
        if (!linked)
        {
            LoveProgressEvents.observeWorn(player, List.of());
            OWNERS.remove(player.getUUID());
            return;
        }
        LoveProgressEvents.observeWorn(player, next);
        Snapshot previous = OWNERS.get(player.getUUID());
        if (previous != null && previous.owner == player && previous.configRevision == configRevision
                && sameStacks(previous.stacks, next)) return;
        List<ItemStack> copies = next.stream().map(ItemStack::copy).toList();
        Set<String> items = new HashSet<>();
        Map<ModifierKey, Bonus> bonuses = new LinkedHashMap<>();
        int blessings = 0;
        int enchantments = 0;
        for (int i = 0; i < copies.size(); i++)
        {
            ItemStack stack = copies.get(i);
            if (stack.isEmpty() || LoveOrbRegistration.isLoveFamily(stack)) continue;
            BlessingDefinitions blessing = BlessingOwners.isUsableBy(stack, player)
                    ? BlessingNbt.getBlessing(stack) : null;
            // Never reinterpret an unusable, owner-bound blessing as its underlying curse.
            if (BlessingNbt.isBlessing(stack) && blessing == null) continue;
            if (!LoveSharingPolicy.isKnown(stack)) continue;
            if (blessing != null) blessings |= 1 << blessing.ordinal();
            else
            {
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
                if (id != null && id.getNamespace().equals("curseofpandora")) items.add(id.getPath());
            }
            collectAttributes(player, stack, i, blessing, bonuses);
            enchantments += enchantments(stack, player.registryAccess(), BlessingEnchantmentLevels.MAX_USEFUL_LEVELS - enchantments);
        }
        OWNERS.put(player.getUUID(), new Snapshot(player, copies, Set.copyOf(items), blessings,
                List.copyOf(bonuses.values()), enchantments, configRevision));
    }

    private static boolean sameStacks(List<ItemStack> previous, List<ItemStack> current)
    {
        if (previous.size() != current.size()) return false;
        for (int i = 0; i < previous.size(); i++)
            if (!ItemStack.matches(previous.get(i), current.get(i))) return false;
        return true;
    }

    private static void collectAttributes(ServerPlayer player, ItemStack stack, int slot,
                                           BlessingDefinitions blessing, Map<ModifierKey, Bonus> bonuses)
    {
        ResourceLocation uuid = sharedId("slot/" + slot);
        SlotContext context = new SlotContext(SLOT, player, slot, false, false);
        if (blessing != null)
        {
            BlessingAttributes.get(blessing, context, uuid, stack).forEach((attr, modifier) ->
                    putBonus(bonuses, attr, modifier));
        }
        else if (stack.getItem() instanceof AttributeItem || stack.getItem() instanceof StabilityCharm)
        {
            // Only these audited providers are called; unknown third-party ICurio code
            // cannot cast a maid to Player, mutate inventories, or trigger player-only APIs.
            CuriosApi.getCurio(stack).ifPresent(curio ->
                    curio.getAttributeModifiers(context, uuid).forEach((attr, modifier) ->
                            putBonus(bonuses, attr, modifier)));
        }
        else if (stack.getItem() instanceof ISlotAdderItem<?> provider)
        {
            for (var adder : provider.getSlotAdder())
            {
                if (adder instanceof AttrAdder attr)
                {
                    putBonus(bonuses, attr.attr(), new AttributeModifier(
                            sharedId("token/" + attr.name()),
                            attr.value().getAsDouble(), attr.op()));
                }
                // SlotAdder is deliberately excluded: sharing never registers Curios slots.
            }
        }
        else
        {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (id != null && id.getNamespace().equals("curseofpandora")
                    && (id.getPath().equals("illusory_affection") || id.getPath().equals("fading_dream")))
                putBonus(bonuses, BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.parse("curseofpandora:reality_index")).orElse(null),
                        new AttributeModifier(uuid, -1, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    private static void putBonus(Map<ModifierKey, Bonus> bonuses, Holder<Attribute> attribute, AttributeModifier modifier)
    {
        if (attribute == null || attribute.value() instanceof SlotAttribute || !Double.isFinite(modifier.amount())) return;
        bonuses.put(new ModifierKey(attribute, modifier.id()), new Bonus(attribute, modifier));
    }

    private static ResourceLocation sharedId(String key)
    {
        return ResourceLocation.fromNamespaceAndPath("blessingofpandora", "love/" + key.replace(':', '/'));
    }

    private static int enchantments(ItemStack stack, net.minecraft.core.HolderLookup.Provider registries, int remaining)
    {
        int total = 0;
        if (remaining <= 0 || stack.isEmpty()) return 0;
        for (var entry : stack.getAllEnchantments(registries.lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)).entrySet())
        {
            if (entry.getKey() != null && entry.getIntValue() > 0)
                total += Math.min(remaining - total, entry.getIntValue());
            if (total >= remaining) break;
        }
        return total;
    }

    private static Snapshot ownerSnapshot(LivingEntity entity)
    {
        return ownerSnapshot(entity, false);
    }

    private static Snapshot ownerSnapshot(LivingEntity entity, boolean duringDeath)
    {
        if (entity.level().isClientSide || maidType == null || entity.getType() != maidType || !duringDeath && !entity.isAlive()
                || entity.isRemoved() || !(entity instanceof TamableAnimal tame) || !tame.isTame()) return null;
        UUID owner = tame.getOwnerUUID();
        Snapshot snapshot = owner == null ? null : OWNERS.get(owner);
        return snapshot != null && snapshot.owner.isAlive() && !snapshot.owner.isRemoved() ? snapshot : null;
    }

    public static boolean active(LivingEntity entity) { return ownerSnapshot(entity) != null; }

    /** LivingDeathEvent runs after Health reaches zero, before another listener can save the maid. */
    public static boolean activeAtDeath(LivingEntity entity) { return ownerSnapshot(entity, true) != null; }

    public static boolean hasAtDeath(LivingEntity entity, String itemPath)
    {
        Snapshot snapshot = ownerSnapshot(entity, true);
        return snapshot != null && snapshot.items.contains(itemPath);
    }

    public static boolean has(LivingEntity entity, String itemPath)
    {
        Snapshot snapshot = ownerSnapshot(entity);
        return snapshot != null && snapshot.items.contains(itemPath);
    }

    public static int blessingMask(LivingEntity entity)
    {
        Snapshot snapshot = ownerSnapshot(entity);
        return snapshot == null ? 0 : snapshot.blessings;
    }

    /** Internal read-only snapshots. Effects must never mutate these stacks. */
    public static List<ItemStack> stacks(LivingEntity entity)
    {
        Snapshot snapshot = ownerSnapshot(entity);
        return snapshot == null ? List.of() : snapshot.stacks;
    }

    public static int enchantmentLevels(LivingEntity entity)
    {
        Snapshot snapshot = ownerSnapshot(entity);
        return snapshot == null ? 0 : snapshot.enchantments;
    }

    public static void tick(LivingEntity maid)
    {
        if (maid.level().isClientSide || maidType == null || maid.getType() != maidType) return;
        Snapshot snapshot = ownerSnapshot(maid);
        if (snapshot == null)
        {
            clear(maid);
            return;
        }
        MaidState state = MAIDS.computeIfAbsent(maid, key -> new MaidState());
        if (state.snapshot != null && !state.snapshot.owner.getUUID().equals(snapshot.owner.getUUID()))
        {
            LovePandoraEffects.clear(maid);
            BlessingBenefits.clear(maid);
        }
        if (state.snapshot != snapshot || maid.tickCount % 20 == maid.getId() % 20 && !attributesIntact(maid, state))
        {
            applyAttributes(maid, state, snapshot);
            state.snapshot = snapshot;
        }
        LovePandoraEffects.tick(maid);
    }

    private static boolean attributesIntact(LivingEntity maid, MaidState state)
    {
        for (var entry : state.applied.entrySet())
        {
            var attribute = maid.getAttribute(entry.getKey().attribute);
            if (attribute != null && !sameModifier(attribute.getModifier(entry.getKey().uuid), entry.getValue()))
                return false;
        }
        return true;
    }

    private static void applyAttributes(LivingEntity maid, MaidState state, Snapshot snapshot)
    {
        Map<ModifierKey, AttributeModifier> wanted = new HashMap<>();
        for (Bonus bonus : snapshot.bonuses)
            wanted.put(new ModifierKey(bonus.attribute, bonus.modifier.id()), bonus.modifier);
        for (var entry : state.applied.entrySet())
        {
            AttributeModifier next = wanted.get(entry.getKey());
            if (!sameModifier(entry.getValue(), next)) remove(maid, entry.getKey());
        }
        for (var entry : wanted.entrySet())
        {
            var attribute = maid.getAttribute(entry.getKey().attribute);
            if (attribute == null) continue;
            var current = attribute.getModifier(entry.getKey().uuid);
            if (sameModifier(current, entry.getValue())) continue;
            if (current != null) attribute.removeModifier(entry.getKey().uuid);
            attribute.addTransientModifier(entry.getValue());
        }
        state.applied.clear();
        state.applied.putAll(wanted);
        if (maid.getHealth() > maid.getMaxHealth()) maid.setHealth(maid.getMaxHealth());
    }

    private static boolean sameModifier(AttributeModifier first, AttributeModifier second)
    {
        return first != null && second != null && first.operation() == second.operation()
                && first.amount() == second.amount();
    }

    private static void remove(LivingEntity maid, ModifierKey key)
    {
        var attribute = maid.getAttribute(key.attribute);
        if (attribute != null) attribute.removeModifier(key.uuid);
    }

    public static void clear(LivingEntity maid)
    {
        MaidState state = MAIDS.remove(maid);
        if (state == null) return;
        for (ModifierKey key : state.applied.keySet()) remove(maid, key);
        LovePandoraEffects.clear(maid);
        if (maid.isAlive() && maid.getHealth() > maid.getMaxHealth()) maid.setHealth(maid.getMaxHealth());
    }

    public static void logout(ServerPlayer player)
    {
        OWNERS.remove(player.getUUID());
        DIRTY.remove(player.getUUID());
        LoveProgressEvents.stopWearing(player);
        EternalLoveEffects.clear(player);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event)
    {
        if (event.getEntity() instanceof ServerPlayer player
                && (DIRTY.remove(player.getUUID()) || player.tickCount % 10 == player.getId() % 10)) refresh(player);
    }

    private static void onLivingTick(EntityTickEvent.Post event) { if (event.getEntity() instanceof LivingEntity living) tick(living); }
    private static void onCurioChange(CurioChangeEvent event)
    {
        if (event.getEntity() instanceof ServerPlayer player) DIRTY.add(player.getUUID());
    }
    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event)
    {
        if (event.getEntity() instanceof ServerPlayer player) logout(player);
    }
    private static void onClone(PlayerEvent.Clone event)
    {
        if (event.getOriginal() instanceof ServerPlayer player) logout(player);
    }
    private static void onDeath(LivingDeathEvent event)
    {
        if (event.getEntity() instanceof ServerPlayer player) logout(player);
        // Maid death may still be canceled by a protection charm. The next living
        // tick (or leave-level event) clears a genuinely dead maid after that decision.
    }
    private static void onEntityLeave(EntityLeaveLevelEvent event)
    {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof LivingEntity entity)
            clear(entity);
    }
    private static void onServerStopped(ServerStoppedEvent event)
    {
        for (LivingEntity maid : List.copyOf(MAIDS.keySet())) clear(maid);
        OWNERS.clear();
        DIRTY.clear();
    }
}
