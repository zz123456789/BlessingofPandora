package com.blessingofpandora;

import net.minecraft.network.FriendlyByteBuf;

/** An immutable server snapshot used only by presentation code. */
public record ReversalSettings(
        String firstMob,
        double firstBaseChancePercent,
        double firstFailureBonusPercent,
        int secondStartY,
        int secondTargetY,
        String thirdEffect,
        double fourthMaxHealth,
        String fourthEffect,
        String fourthMob,
        String fifthMob,
        double fifthBaseChancePercent,
        double fifthFailureBonusPercent,
        int sixthExperience,
        double seventhBaseChancePercent,
        double seventhCurseBonusPercent)
{
    static final int MAX_ID_LENGTH = 256;
    private static volatile ReversalSettings serverSettings;

    // Match the server's effective rule even for snapshots constructed without capture().
    public ReversalSettings
    {
        firstMob = boundedId(firstMob, BlessingOfPandoraConfig.DEFAULT_FIRST_MOB);
        thirdEffect = boundedId(thirdEffect, BlessingOfPandoraConfig.DEFAULT_THIRD_EFFECT);
        fourthEffect = boundedId(fourthEffect, BlessingOfPandoraConfig.DEFAULT_FOURTH_EFFECT);
        fourthMob = boundedId(fourthMob, BlessingOfPandoraConfig.DEFAULT_FOURTH_MOB);
        fifthMob = boundedId(fifthMob, BlessingOfPandoraConfig.DEFAULT_FIFTH_MOB);
    }

    static String boundedId(String id, String fallback)
    {
        return id != null && id.length() <= MAX_ID_LENGTH ? id : fallback;
    }

    public static ReversalSettings capture()
    {
        return new ReversalSettings(
                BlessingOfPandoraConfig.firstMob(),
                BlessingOfPandoraConfig.firstBaseChancePercent(),
                BlessingOfPandoraConfig.firstFailureBonusPercent(),
                BlessingOfPandoraConfig.secondStartY(),
                BlessingOfPandoraConfig.secondTargetY(),
                BlessingOfPandoraConfig.thirdEffect(),
                BlessingOfPandoraConfig.fourthMaxHealth(),
                BlessingOfPandoraConfig.fourthEffect(),
                BlessingOfPandoraConfig.fourthMob(),
                BlessingOfPandoraConfig.fifthMob(),
                BlessingOfPandoraConfig.fifthBaseChancePercent(),
                BlessingOfPandoraConfig.fifthFailureBonusPercent(),
                BlessingOfPandoraConfig.sixthExperience(),
                BlessingOfPandoraConfig.seventhBaseChancePercent(),
                BlessingOfPandoraConfig.seventhCurseBonusPercent());
    }

    public static ReversalSettings display()
    {
        ReversalSettings value = serverSettings;
        return value == null ? capture() : value;
    }

    public static void setServerSettings(ReversalSettings value)
    {
        serverSettings = value;
    }

    public void encode(FriendlyByteBuf buffer)
    {
        buffer.writeUtf(firstMob, MAX_ID_LENGTH);
        buffer.writeDouble(firstBaseChancePercent);
        buffer.writeDouble(firstFailureBonusPercent);
        buffer.writeInt(secondStartY);
        buffer.writeInt(secondTargetY);
        buffer.writeUtf(thirdEffect, MAX_ID_LENGTH);
        buffer.writeDouble(fourthMaxHealth);
        buffer.writeUtf(fourthEffect, MAX_ID_LENGTH);
        buffer.writeUtf(fourthMob, MAX_ID_LENGTH);
        buffer.writeUtf(fifthMob, MAX_ID_LENGTH);
        buffer.writeDouble(fifthBaseChancePercent);
        buffer.writeDouble(fifthFailureBonusPercent);
        buffer.writeInt(sixthExperience);
        buffer.writeDouble(seventhBaseChancePercent);
        buffer.writeDouble(seventhCurseBonusPercent);
    }

    public static ReversalSettings decode(FriendlyByteBuf buffer)
    {
        return new ReversalSettings(
                buffer.readUtf(MAX_ID_LENGTH),
                buffer.readDouble(),
                buffer.readDouble(),
                buffer.readInt(),
                buffer.readInt(),
                buffer.readUtf(MAX_ID_LENGTH),
                buffer.readDouble(),
                buffer.readUtf(MAX_ID_LENGTH),
                buffer.readUtf(MAX_ID_LENGTH),
                buffer.readUtf(MAX_ID_LENGTH),
                buffer.readDouble(),
                buffer.readDouble(),
                buffer.readInt(),
                buffer.readDouble(),
                buffer.readDouble());
    }
}

