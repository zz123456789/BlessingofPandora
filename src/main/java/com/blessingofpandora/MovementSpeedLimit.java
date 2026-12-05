package com.blessingofpandora;

import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

/** The zero-value modifier is both the saved player preference and its vanilla network representation. */
public final class MovementSpeedLimit
{
    // Vanilla players walk at 0.1. The generic movement attribute has a different default.
    public static final double MAXIMUM = 0.15;
    private static final UUID ID = UUID.fromString("eb595650-2a0f-4df1-9c0d-576c99232176");
    private static final AttributeModifier MARKER = new AttributeModifier(
            ID, "blessingofpandora.movement_speed_limit", 0, AttributeModifier.Operation.ADDITION);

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
