package com.blessingofpandora;

import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.resources.ResourceLocation;

/** The zero-value modifier is both the saved player preference and its vanilla network representation. */
public final class MovementSpeedLimit
{
    // Vanilla players walk at 0.1. The generic movement attribute has a different default.
    public static final double MAXIMUM = 0.15;
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(BlessingOfPandora.MODID, "movement_speed_limit");
    private static final AttributeModifier MARKER = new AttributeModifier(
            ID, 0, AttributeModifier.Operation.ADD_VALUE);

    private MovementSpeedLimit() {}

    public static boolean isEnabled(Player player)
    {
        return player.getAttributes().hasModifier(Attributes.MOVEMENT_SPEED, ID);
    }

    public static void setEnabled(Player player, boolean enabled)
    {
        if (enabled == isEnabled(player)) return;
        AttributeInstance movement = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (movement == null) return;
        if (enabled) movement.addPermanentModifier(MARKER);
        else movement.removeModifier(ID);
    }

    public static double limit(AttributeInstance movement, double value)
    {
        return value > MAXIMUM && movement.getModifier(ID) != null ? MAXIMUM : value;
    }
}
