package com.blessingofpandora;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.Holder;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.EnumSet;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import java.util.WeakHashMap;

/** Positive effects only. Never invokes Curse of Pandora's penalty-bearing ticking tokens. */
@EventBusSubscriber(modid = BlessingOfPandora.MODID)
public final class BlessingBenefits
{
    public static final ResourceLocation FREEDOM_SPEED = ResourceLocation.fromNamespaceAndPath(BlessingOfPandora.MODID, "modifier/" + "b1e55b1e-1600-4000-8000-000000000001");
    public static final ResourceLocation INFINITY_REACH = ResourceLocation.fromNamespaceAndPath(BlessingOfPandora.MODID, "modifier/" + "b1e55b1e-1600-4000-8000-000000000002");
    public static final ResourceLocation SPIRIT_HEALTH = ResourceLocation.fromNamespaceAndPath(BlessingOfPandora.MODID, "modifier/" + "b1e55b1e-1600-4000-8000-000000000003");
    public static final ResourceLocation STRENGTH_ATTACK = ResourceLocation.fromNamespaceAndPath(BlessingOfPandora.MODID, "modifier/" + "b1e55b1e-1600-4000-8000-000000000004");
    public static final ResourceLocation STRENGTH_SPEED = ResourceLocation.fromNamespaceAndPath(BlessingOfPandora.MODID, "modifier/" + "b1e55b1e-1600-4000-8000-000000000005");
    // A transient zero modifier also synchronizes the filter to the movement-controlling client.
    public static final ResourceLocation IGNORE_SLOWNESS = ResourceLocation.fromNamespaceAndPath(BlessingOfPandora.MODID, "modifier/" + "b1e55b1e-1600-4000-8000-000000000006");
    public static final String SPIRIT_FED_TICKS = "blessingofpandora:spirit_fed_ticks";
    private static final TagKey<DamageType> NO_SCALE = TagKey.create(
            Registries.DAMAGE_TYPE, ResourceLocation.parse("l2damagetracker:no_scale"));
    private static final Map<LivingEntity, State> STATES = new WeakHashMap<>();
    private static final BlessingDefinitions[] DEFINITIONS = BlessingDefinitions.values();
    private static final int ALL = (1 << DEFINITIONS.length) - 1;
    private static final int REQUIEM = 1 << BlessingDefinitions.REQUIEM.ordinal();
    private static final int OFFENSE = REQUIEM | (1 << BlessingDefinitions.FEARLESSNESS.ordinal());
    private static final int LIBERATION = 1 << BlessingDefinitions.LIBERATION.ordinal();

    private static final class State
    {
        final Map<LivingEntity, FearlessnessMarks> marks = new WeakHashMap<>();
        final Map<LivingEntity, RequiemCombo> combos = new WeakHashMap<>();
    }

    private BlessingBenefits() {}

    /** Called only outside Curios attribute/capability callbacks to avoid recursive inventory updates. */
    public static EnumSet<BlessingDefinitions> equipped(LivingEntity wearer)
    {
        int mask = equippedMask(wearer, ALL, false);
        EnumSet<BlessingDefinitions> active = EnumSet.noneOf(BlessingDefinitions.class);
        for (BlessingDefinitions definition : DEFINITIONS)
        {
            if (contains(mask, definition)) active.add(definition);
        }
        return active;
    }

    private static int equippedMask(LivingEntity wearer, int wanted, boolean updateSlots)
    {
        return equippedMask(wearer, wanted, updateSlots, null);
    }

    private static int equippedMask(LivingEntity wearer, int wanted, boolean updateSlots,
                                    java.util.List<ItemStack> damageEquipment)
    {
        if (!wearer.isAlive()) return 0;
        var inventory = CuriosApi.getCuriosInventory(wearer).orElse(null);
        if (inventory == null) return 0;
        int active = 0;
        for (var handler : inventory.getCurios().values())
        {
            var stacks = handler.getStacks();
            for (int i = 0; i < stacks.getSlots(); i++)
            {
                // Always read the slot. Curios and inherited holders may update on access.
                ItemStack stack = stacks.getStackInSlot(i);
                if (stack.isEmpty() || !EquippedPandora.active(handler, i)) continue;
                if (damageEquipment != null) damageEquipment.add(stack);
                if (active == wanted && damageEquipment == null) continue;
                BlessingDefinitions definition = BlessingNbt.getUsableBlessing(stack, wearer, wanted & ~active);
                if (definition != null) active |= 1 << definition.ordinal();
                // NeoForge holds the children in a read-only component, not projected Curios slots.
                if (active == wanted && damageEquipment == null) continue;
                for (ItemStack child : EquippedPandora.contents(stack))
                {
                    if (damageEquipment != null && !child.isEmpty()) damageEquipment.add(child);
                    definition = BlessingNbt.getUsableBlessing(child, wearer, wanted & ~active);
                    if (definition != null) active |= 1 << definition.ordinal();
                    if (active == wanted && damageEquipment == null) break;
                }
            }
        }
        if (updateSlots) BlessingSlots.apply(inventory, active);
        return active;
    }

    static boolean contains(int mask, BlessingDefinitions definition)
    {
        return (mask & 1 << definition.ordinal()) != 0;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingTick(EntityTickEvent.Post event)
    {
        if (!(event.getEntity() instanceof LivingEntity wearer)) return;
        if (!wearer.level().isClientSide) tick(wearer);
    }

    public static void tick(LivingEntity wearer)
    {
        int active = equippedMask(wearer, ALL, true);
        conditionalMultiplier(wearer, Attributes.ATTACK_SPEED, FREEDOM_SPEED,
                "freedom_attack_speed", contains(active, BlessingDefinitions.FREEDOM), 0.5, 1.0);
        conditionalMultiplier(wearer, Attributes.ENTITY_INTERACTION_RANGE, INFINITY_REACH,
                "infinity_attack_reach", contains(active, BlessingDefinitions.INFINITY), 2.0, 0.5);

        State state = STATES.get(wearer);
        int food = wearer instanceof Player player ? player.getFoodData().getFoodLevel() : -1;
        int fedTicks = BlessingBenefitMath.updateSpiritTimer(wearer.getPersistentData(),
                contains(active, BlessingDefinitions.SPIRIT) && food >= 14);
        if (state != null)
        {
            if (!contains(active, BlessingDefinitions.FEARLESSNESS)) state.marks.clear();
            else state.marks.entrySet().removeIf(entry -> !entry.getKey().isAlive()
                    || entry.getKey().level() != wearer.level()
                    || entry.getValue().empty(wearer.level().getGameTime()));
            if (!contains(active, BlessingDefinitions.REQUIEM)) state.combos.clear();
            else state.combos.entrySet().removeIf(entry -> !entry.getKey().isAlive()
                    || entry.getKey().level() != wearer.level()
                    || entry.getValue().layers(wearer.level().getGameTime()) == 0);
        }
        var attributes = wearer.getAttributes();
        boolean hadSpiritHealth = attributes.hasModifier(Attributes.MAX_HEALTH, SPIRIT_HEALTH);
        AttributeInstance health = fedTicks >= 2400 || hadSpiritHealth
                ? wearer.getAttribute(Attributes.MAX_HEALTH) : null;
        setModifier(health, SPIRIT_HEALTH, "spirit_max_health",
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, 1.0, fedTicks >= 2400);

        // Strength must see this tick's total, including other sources of reality.
        AttributeInstance reality = BlessingAttributes.apply(wearer, active);
        boolean strength = contains(active, BlessingDefinitions.STRENGTH);
        double foodBonus = strength && reality != null ? BlessingBenefitMath.foodBonus(food, reality.getValue()) : 0;
        AttributeInstance attack = neededAttribute(wearer, Attributes.ATTACK_DAMAGE,
                STRENGTH_ATTACK, foodBonus > 0);
        setModifier(attack, STRENGTH_ATTACK, "strength_attack_damage",
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE, foodBonus, foodBonus > 0);
        boolean ignoreSlowness = strength && food >= 20;
        AttributeInstance movement = foodBonus > 0 || ignoreSlowness
                || attributes.hasModifier(Attributes.MOVEMENT_SPEED, STRENGTH_SPEED)
                || attributes.hasModifier(Attributes.MOVEMENT_SPEED, IGNORE_SLOWNESS)
                ? wearer.getAttribute(Attributes.MOVEMENT_SPEED) : null;
        setModifier(movement, STRENGTH_SPEED, "strength_movement_speed",
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE, foodBonus, foodBonus > 0);
        setModifier(movement, IGNORE_SLOWNESS, "strength_ignore_slowness",
                AttributeModifier.Operation.ADD_VALUE, 0, ignoreSlowness);
        if (hadSpiritHealth && fedTicks < 2400 && wearer.getHealth() > wearer.getMaxHealth())
            wearer.setHealth(wearer.getMaxHealth());
        if (state != null && state.marks.isEmpty() && state.combos.isEmpty()) STATES.remove(wearer);
    }

    static AttributeInstance neededAttribute(LivingEntity wearer, Holder<Attribute> attribute, ResourceLocation id, boolean active)
    {
        // Looking for our residual ResourceLocation does not create an otherwise unused AttributeInstance.
        return active || wearer.getAttributes().hasModifier(attribute, id) ? wearer.getAttribute(attribute) : null;
    }

    private static void conditionalMultiplier(LivingEntity wearer, Holder<Attribute> type, ResourceLocation id, String name,
                                              boolean equipped, double threshold, double bonus)
    {
        AttributeInstance attribute = neededAttribute(wearer, type, id, equipped);
        boolean active = equipped && attribute != null
                && BlessingBenefitMath.valueWithout(attribute, id, false) <= threshold;
        setModifier(attribute, id, name, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, bonus, active);
    }

    static void setModifier(AttributeInstance attribute, ResourceLocation id, String name,
                            AttributeModifier.Operation operation, double amount, boolean active)
    {
        if (attribute == null) return;
        AttributeModifier old = attribute.getModifier(id);
        if (active && old != null && old.amount() == amount && old.operation() == operation) return;
        if (old != null) attribute.removeModifier(id);
        if (active)
        {
            AttributeModifier modifier = new AttributeModifier(id, amount, operation);
            // Preserve the earned health cap while the game loads saved Health, before the first tick.
            // Only our own ResourceLocation is persisted; tick revalidates equipment, owner and food before retaining it.
            if (id.equals(SPIRIT_HEALTH)) attribute.addPermanentModifier(modifier);
            else attribute.addTransientModifier(modifier);
        }
    }

    /** Runs after the Forge hurt event but before armor/absorption, like the original positive effect. */
    public static float modifyDamage(LivingEntity target, DamageSource source, float amount)
    {
        if (target.level().isClientSide || !Float.isFinite(amount) || amount <= 0 || source.is(NO_SCALE)
                || !(source.getEntity() instanceof LivingEntity wearer) || wearer == target)
            return amount;
        int active = equippedMask(wearer, OFFENSE, false);
        State state = STATES.get(wearer);
        long now = wearer.level().getGameTime();
        double result = amount;
        if (contains(active, BlessingDefinitions.FEARLESSNESS))
        {
            if (state == null) state = STATES.computeIfAbsent(wearer, key -> new State());
            FearlessnessMarks marks = state.marks.computeIfAbsent(target, key -> new FearlessnessMarks());
            result *= 1.0 + marks.mature(now) * 0.2;
            marks.hit(now);
        }
        else if (state != null) state.marks.clear();
        if (state != null)
        {
            if (contains(active, BlessingDefinitions.REQUIEM))
            {
                RequiemCombo combo = state.combos.get(target);
                if (combo != null) result *= 1.0 + combo.layers(now) * 0.1;
            }
            else state.combos.clear();
        }
        return (float) Math.min(Float.MAX_VALUE, result);
    }

    /** At vanilla's health-damage commit, after armor, absorption and Forge/L2 damage listeners. */
    public static float finalizeDamage(LivingEntity target, DamageSource source, float amount)
    {
        if (target.level().isClientSide || !Float.isFinite(amount) || amount <= 0) return amount;
        LivingEntity attacker = source.getEntity() instanceof LivingEntity entity && entity != target ? entity : null;
        // Armor and damage listeners may change equipment after modifyDamage. Recheck only Requiem.
        boolean wearingRequiem = attacker != null && equippedMask(attacker, REQUIEM, false) != 0;
        boolean requiem = wearingRequiem && !source.is(NO_SCALE);
        // Only reuse references within this damage commit. Never share them with the
        // attack phase or a later hit, even when those events occur on the same tick.
        var equipment = new java.util.ArrayList<ItemStack>();
        int protection = equippedMask(target, LIBERATION, false, equipment) != 0
                ? BlessingEnchantmentLevels.total(target, equipment) : 0;
        float result = BlessingBenefitMath.finalDamage(amount, requiem ? target.getMaxHealth() : 0, requiem, protection);
        if (requiem && result > 0)
        {
            STATES.computeIfAbsent(attacker, key -> new State()).combos
                    .computeIfAbsent(target, key -> new RequiemCombo()).hit(attacker.level().getGameTime());
        }
        else if (attacker != null && !wearingRequiem)
        {
            State state = STATES.get(attacker);
            if (state != null) state.combos.clear();
        }
        return result;
    }

    public static void clear(LivingEntity wearer)
    {
        STATES.remove(wearer);
        BlessingAttributes.apply(wearer, 0);
        CompoundTag data = wearer.getPersistentData();
        if (data.contains(SPIRIT_FED_TICKS)) data.remove(SPIRIT_FED_TICKS);
        AttributeInstance health = neededAttribute(wearer, Attributes.MAX_HEALTH, SPIRIT_HEALTH, false);
        boolean hadSpiritHealth = health != null && health.getModifier(SPIRIT_HEALTH) != null;
        remove(wearer, Attributes.ATTACK_SPEED, FREEDOM_SPEED);
        remove(wearer, Attributes.ENTITY_INTERACTION_RANGE, INFINITY_REACH);
        if (health != null) health.removeModifier(SPIRIT_HEALTH);
        remove(wearer, Attributes.ATTACK_DAMAGE, STRENGTH_ATTACK);
        remove(wearer, Attributes.MOVEMENT_SPEED, STRENGTH_SPEED);
        remove(wearer, Attributes.MOVEMENT_SPEED, IGNORE_SLOWNESS);
        if (hadSpiritHealth && wearer.isAlive() && wearer.getHealth() > wearer.getMaxHealth())
            wearer.setHealth(wearer.getMaxHealth());
    }

    private static void remove(LivingEntity wearer, Holder<Attribute> attribute, ResourceLocation id)
    {
        AttributeInstance instance = neededAttribute(wearer, attribute, id, false);
        if (instance != null) instance.removeModifier(id);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST) public static void onDeath(LivingDeathEvent event)
    {
        if (!event.getEntity().level().isClientSide) clear(event.getEntity());
    }
    @SubscribeEvent public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) { STATES.remove(event.getEntity()); }
    @SubscribeEvent public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) { STATES.remove(event.getEntity()); }
    @SubscribeEvent public static void onServerStopped(ServerStoppedEvent event) { STATES.clear(); }
}
