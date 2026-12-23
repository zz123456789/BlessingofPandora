package com.blessingofpandora;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import java.util.List;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;

@Mod.EventBusSubscriber(
        modid = BlessingOfPandora.MODID,
        bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BlessingOfPandoraConfig
{
    private static final Logger LOGGER = LogUtils.getLogger();
    static final String DEFAULT_FIRST_MOB = "minecraft:wither";
    static final String DEFAULT_THIRD_EFFECT = "minecraft:invisibility";
    static final String DEFAULT_FOURTH_EFFECT = "minecraft:weakness";
    static final String DEFAULT_FOURTH_MOB = "any";
    static final String DEFAULT_FIFTH_MOB = "minecraft:warden";

    public static final ForgeConfigSpec SPEC;
    public static final String FILE_NAME = "blessingofpandora.toml";
    public static final ForgeConfigSpec.BooleanValue ENABLE_COMMANDS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_DETAILED_LOGS;
    public static final ForgeConfigSpec.BooleanValue GIVE_STARTING_NECKLACE;
    public static final ForgeConfigSpec.BooleanValue GIVE_STARTING_CURSES;
    public static final ForgeConfigSpec.BooleanValue GIVE_STARTING_CORD;
    public static final ForgeConfigSpec.BooleanValue CORD_ENABLED;
    public static final ForgeConfigSpec.IntValue MAX_SAME_ORB_COUNT;
    public static final ForgeConfigSpec.BooleanValue CURSE_EATER_OFFHAND;
    public static final ForgeConfigSpec.BooleanValue CURSE_EATER_BOOKS;
    public static final ForgeConfigSpec.BooleanValue CURSE_EATER_TRANSFER_ONLY;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> CURSE_EATER_BLACKLIST;
    public static final ForgeConfigSpec.DoubleValue ORB_LOOT_MULTIPLIER;
    public static final ForgeConfigSpec.BooleanValue SHOW_ORB_NOTIFICATIONS;

    public static final ForgeConfigSpec.ConfigValue<String> FIRST_MOB;
    public static final ForgeConfigSpec.DoubleValue FIRST_BASE_CHANCE_PERCENT;
    public static final ForgeConfigSpec.DoubleValue FIRST_FAILURE_BONUS_PERCENT;

    public static final ForgeConfigSpec.IntValue SECOND_START_Y;
    public static final ForgeConfigSpec.IntValue SECOND_TARGET_Y;

    public static final ForgeConfigSpec.ConfigValue<String> THIRD_EFFECT;

    public static final ForgeConfigSpec.DoubleValue FOURTH_MAX_HEALTH;
    public static final ForgeConfigSpec.ConfigValue<String> FOURTH_EFFECT;
    public static final ForgeConfigSpec.ConfigValue<String> FOURTH_MOB;

    public static final ForgeConfigSpec.ConfigValue<String> FIFTH_MOB;
    public static final ForgeConfigSpec.DoubleValue FIFTH_BASE_CHANCE_PERCENT;
    public static final ForgeConfigSpec.DoubleValue FIFTH_FAILURE_BONUS_PERCENT;

    public static final ForgeConfigSpec.IntValue SIXTH_EXPERIENCE;
    private static final ForgeConfigSpec.BooleanValue SIXTH_EXPERIENCE_DEFAULT_MIGRATED;

    public static final ForgeConfigSpec.DoubleValue SEVENTH_BASE_CHANCE_PERCENT;
    public static final ForgeConfigSpec.DoubleValue SEVENTH_CURSE_BONUS_PERCENT;
    public static final ForgeConfigSpec.BooleanValue SEVENTH_CLEAR_CURSE_ENCHANTMENTS;

    static
    {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        GIVE_STARTING_NECKLACE = builder
                .comment("首次进入世界是否赠送潘多拉项链。默认 true。关闭后不赠送项链和手串绳，不影响已领取的物品。")
                .define("giveStartingNecklace", true);
        GIVE_STARTING_CURSES = builder
                .comment("首次进入世界是否赠送七个现实诅咒。默认 true，未赠送项链时直接给予玩家。")
                .define("giveStartingCurses", true);
        GIVE_STARTING_CORD = builder
                .comment("是否在开局赠送的潘多拉项链中加入一根手串绳。默认 true，仅在赠送项链且启用手串时生效。")
                .define("giveStartingCord", true);
        ENABLE_COMMANDS = builder
                .comment("是否启用 /blessingofpandora 和 /giveblessing 管理员指令；默认 false，修改后需重启。")
                .define("enableCommands", false);
        ENABLE_DETAILED_LOGS = builder
                .comment("是否输出潘多拉之祝的详细调试日志；默认 false。")
                .define("enableDetailedLogs", false);

        builder.comment("潘多拉手串与宝珠").push("orbs");
        CORD_ENABLED = builder
                .comment("是否启用潘多拉手串。默认 true。关闭后不赠送手串绳，串上宝珠不再生效，已有宝珠仍可取出。修改后重启游戏或服务器。")
                .define("cordEnabled", true);
        MAX_SAME_ORB_COUNT = builder
                .comment("每位玩家所有已佩戴手串中，同种普通宝珠最多生效几颗。默认 0 表示不限。独立佩戴的宝珠不计入此上限。修改后重启游戏或服务器。")
                .defineInRange("maxSameOrbCount", 0, 0, 65_535);
        CURSE_EATER_OFFHAND = builder
                .comment("是否允许噬咒宝珠处理副手物品。默认 true。")
                .define("curseEaterOffhand", true);
        CURSE_EATER_BOOKS = builder
                .comment("是否允许噬咒宝珠处理附魔书。默认 true。关闭后主手与副手的附魔书都会保留。")
                .define("curseEaterBooks", true);
        CURSE_EATER_TRANSFER_ONLY = builder
                .comment("噬咒宝珠是否仅转移诅咒附魔。默认 false。开启后，未佩戴第七诅咒「咒缚」时保留手持物品上的所有附魔。")
                .define("curseEaterTransferOnly", false);
        CURSE_EATER_BLACKLIST = builder
                .comment("噬咒宝珠不清除也不转移的诅咒附魔注册 ID。默认为空，示例 [\"minecraft:binding_curse\", \"minecraft:vanishing_curse\"]。")
                .defineListAllowEmpty("curseEaterBlacklist", List.<String>of(), BlessingOfPandoraConfig::validEnchantmentId);
        ORB_LOOT_MULTIPLIER = builder
                .comment("潘多拉之祝新增宝珠在战利品箱中的抽取次数倍率。默认 1.0，0 关闭生成。幸运加成一同缩放，仍受潘多拉之咒的抽取次数上限约束。")
                .defineInRange("orbLootMultiplier", 1.0, 0.0, 64.0);
        SHOW_ORB_NOTIFICATIONS = builder
                .comment("是否在快捷栏上方显示宝珠生效提示。默认 true。")
                .define("showOrbNotifications", true);
        builder.pop();

        builder.comment("现实第一诅咒：囚笼 → 理想第一祝福：自由")
                .push("reversal_first");
        FIRST_MOB = builder
                .comment("玩家或其仆从需击杀的生物 ID，填写 any 表示任意生物。需佩戴对应诅咒并允许自动反转。最长 256 个字符，超长时使用默认值 " + DEFAULT_FIRST_MOB + "。")
                .define("mob", DEFAULT_FIRST_MOB);
        FIRST_BASE_CHANCE_PERCENT = builder
                .comment("佩戴第一诅咒且允许自动反转时，每次击杀目标的基础转化概率，单位为百分比；默认 20，即 20%。")
                .defineInRange("baseChancePercent", 20.0, 0.0, 100.0);
        FIRST_FAILURE_BONUS_PERCENT = builder
                .comment("每次符合条件但未转化的击杀，为后续击杀增加的概率，单位为百分点；默认 10，最高累计至 100%；失败次数在卸下、重登和死亡后保留，成功转化后重置。")
                .defineInRange("failureBonusPercent", 10.0, 0.0, 100.0);
        builder.pop();

        builder.comment("现实第二诅咒：制限 → 理想第二祝福：无限")
                .push("reversal_second");
        SECOND_START_Y = builder
                .comment("在主世界开始下落的最低 Y 坐标；默认 666。")
                .defineInRange("startY", 666, -4096, 4096);
        SECOND_TARGET_Y = builder
                .comment("下落必须到达的 Y 坐标或更低位置；默认 -60。")
                .defineInRange("targetY", -60, -4096, 4096);
        builder.pop();

        builder.comment("现实第三诅咒：血肉 → 理想第三祝福：精神")
                .push("reversal_third");
        THIRD_EFFECT = builder
                .comment("被闪电击中时必须拥有的药水效果 ID。最长 256 个字符，超长时使用默认值 " + DEFAULT_THIRD_EFFECT + "（隐身）。")
                .define("effect", DEFAULT_THIRD_EFFECT);
        builder.pop();

        builder.comment("现实第四诅咒：羸弱 → 理想第四祝福：强壮")
                .push("reversal_fourth");
        FOURTH_MAX_HEALTH = builder
                .comment("被击杀生物的最低生命上限，单位为生命值（2 点 = 1 颗心）；默认 325。")
                .defineInRange("maxHealth", 325.0, 1.0, 1000000.0);
        FOURTH_EFFECT = builder
                .comment("被击杀生物必须拥有的药水效果 ID。最长 256 个字符，超长时使用默认值 " + DEFAULT_FOURTH_EFFECT + "（虚弱）。")
                .define("effect", DEFAULT_FOURTH_EFFECT);
        FOURTH_MOB = builder
                .comment("玩家或其仆从需击杀的生物 ID，填写 any 表示任意生物。需佩戴对应诅咒并允许自动反转。最长 256 个字符，超长时使用默认值 " + DEFAULT_FOURTH_MOB + "。")
                .define("mob", DEFAULT_FOURTH_MOB);
        builder.pop();

        builder.comment("现实第五诅咒：恐惧 → 理想第五祝福：无畏")
                .push("reversal_fifth");
        FIFTH_MOB = builder
                .comment("玩家或其仆从需击杀的生物 ID，填写 any 表示任意生物。需佩戴对应诅咒并允许自动反转。最长 256 个字符，超长时使用默认值 " + DEFAULT_FIFTH_MOB + "。")
                .define("mob", DEFAULT_FIFTH_MOB);
        FIFTH_BASE_CHANCE_PERCENT = builder
                .comment("佩戴第五诅咒且允许自动反转时，每次击杀目标的基础转化概率，单位为百分比；默认 20，即 20%。")
                .defineInRange("baseChancePercent", 20.0, 0.0, 100.0);
        FIFTH_FAILURE_BONUS_PERCENT = builder
                .comment("每次符合条件但未转化的击杀，为后续击杀增加的概率，单位为百分点；默认 10，最高累计至 100%；失败次数在卸下、重登和死亡后保留，成功转化后重置。")
                .defineInRange("failureBonusPercent", 10.0, 0.0, 100.0);
        builder.pop();

        builder.comment("现实第六诅咒：碎魂 → 理想第六祝福：安魂")
                .push("reversal_sixth");
        SIXTH_EXPERIENCE = builder
                .comment("拥有塑魂效果时需要累计吸收的经验点数；默认 1200000。")
                .defineInRange("experience", 1_200_000, 1, 1_000_000_000);
        SIXTH_EXPERIENCE_DEFAULT_MIGRATED = builder
                .comment("模组自动记录第六诅咒的默认经验是否已升级到 1200000；自定义门槛请修改 experience。")
                .define("experienceDefaultMigrated", false);
        builder.pop();

        builder.comment("现实第七诅咒：咒缚 → 理想第七祝福：解脱")
                .push("reversal_seventh");
        SEVENTH_BASE_CHANCE_PERCENT = builder
                .comment("连续佩戴第七诅咒满 20 个游戏刻（正常 1 秒）后，每刻的基础转化概率，单位为百分比。默认 0.0001，即 0.0001%。")
                .defineInRange("baseChancePercent", 0.0001, 0.0, 100.0);
        SEVENTH_CURSE_BONUS_PERCENT = builder
                .comment("每个诅咒附魔提供的每游戏刻额外转化概率，单位为百分比；默认 0.0005，即增加 0.0005%。")
                .defineInRange("curseBonusPercent", 0.0005, 0.0, 100.0);
        SEVENTH_CLEAR_CURSE_ENCHANTMENTS = builder
                .comment("第七诅咒转化为祝福时是否清除该物品上的诅咒附魔（包含潘多拉诅咒）；默认 true，false 时保留全部附魔；不影响普通附魔及其他装备。")
                .define("clearCurseEnchantmentsOnConversion", true);
        builder.pop();

        SPEC = builder.build();
    }

    private BlessingOfPandoraConfig()
    {
    }

    @SubscribeEvent
    public static void onConfigLoad(ModConfigEvent event)
    {
        if (event.getConfig().getSpec() != SPEC)
        {
            return;
        }
        if (event instanceof ModConfigEvent.Loading || event instanceof ModConfigEvent.Reloading)
        {
            warnIfTooLong("reversal_first.mob", FIRST_MOB);
            warnIfTooLong("reversal_third.effect", THIRD_EFFECT);
            warnIfTooLong("reversal_fourth.effect", FOURTH_EFFECT);
            warnIfTooLong("reversal_fourth.mob", FOURTH_MOB);
            warnIfTooLong("reversal_fifth.mob", FIFTH_MOB);
        }
        if (event instanceof ModConfigEvent.Loading) loadCordRules();
        if (event instanceof ModConfigEvent.Loading && !SIXTH_EXPERIENCE_DEFAULT_MIGRATED.get())
        {
            if (SIXTH_EXPERIENCE.get() == 2_000_000)
            {
                SIXTH_EXPERIENCE.set(SIXTH_EXPERIENCE.getDefault());
            }
            SIXTH_EXPERIENCE_DEFAULT_MIGRATED.set(true);
            SPEC.save();
        }
        if (event instanceof ModConfigEvent.Reloading)
        {
            net.minecraft.server.MinecraftServer server =
                    net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
            if (server != null)
            {
                server.execute(() -> server.getPlayerList().getPlayers().forEach(player -> {
                    com.blessingofpandora.network.BlessingNetwork.syncConfig(player);
                    BlessingReversals.syncReversalState(player);
                }));
            }
        }
    }

    // Warn once per load, not on each kill or sync. Keep the original text for pack authors.
    private static void warnIfTooLong(String key, ForgeConfigSpec.ConfigValue<String> entry)
    {
        int length = entry.get().length();
        if (length > ReversalSettings.MAX_ID_LENGTH)
            LOGGER.warn("{} {} has {} characters, maximum {}. Using default {} until corrected.",
                    FILE_NAME, key, length, ReversalSettings.MAX_ID_LENGTH, entry.getDefault());
    }

    // Curios can keep attribute modifiers for the lifetime of a worn item. Do not
    // change the rules behind those modifiers during a live configuration reload.
    private record CordRules(boolean enabled, int limit) {}
    private record ServerOrbRules(CordRules cord, boolean offhand, boolean books, boolean transferOnly) {}
    private static volatile CordRules localRules = new CordRules(true, 0);
    private static volatile ServerOrbRules remoteRules;

    static void loadCordRules()
    {
        localRules = new CordRules(CORD_ENABLED.get(), MAX_SAME_ORB_COUNT.get());
    }

    public static void setServerOrbRules(boolean enabled, int limit, boolean offhand, boolean books, boolean transferOnly)
    {
        remoteRules = new ServerOrbRules(new CordRules(enabled, Math.max(0, Math.min(65_535, limit))),
                offhand, books, transferOnly);
    }

    public static void clearServerCordRules()
    {
        remoteRules = null;
    }

    private static ServerOrbRules remoteOrbRules()
    {
        ServerOrbRules rules = remoteRules;
        // An integrated server always owns the rules, even after leaving a remote world.
        return rules != null && net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer() == null
                ? rules : null;
    }

    private static CordRules activeRules()
    {
        ServerOrbRules rules = remoteOrbRules();
        return rules != null ? rules.cord() : localRules;
    }

    public static boolean cordEnabled() { return activeRules().enabled(); }
    public static int maxSameOrbCount() { return activeRules().limit(); }
    // The orb policies, unlike attribute-bearing cord rules, may change on reload.
    public static boolean curseEaterOffhand()
    {
        ServerOrbRules rules = remoteOrbRules();
        return rules != null ? rules.offhand() : !SPEC.isLoaded() || CURSE_EATER_OFFHAND.get();
    }

    public static boolean curseEaterBooks()
    {
        ServerOrbRules rules = remoteOrbRules();
        return rules != null ? rules.books() : !SPEC.isLoaded() || CURSE_EATER_BOOKS.get();
    }

    public static boolean curseEaterTransferOnly()
    {
        ServerOrbRules rules = remoteOrbRules();
        return rules != null ? rules.transferOnly() : SPEC.isLoaded() && CURSE_EATER_TRANSFER_ONLY.get();
    }

    public static boolean showOrbNotifications() { return SHOW_ORB_NOTIFICATIONS.get(); }

    public static double orbLootMultiplier()
    {
        double value = ORB_LOOT_MULTIPLIER.get();
        return Double.isFinite(value) ? Math.max(0.0, Math.min(64.0, value)) : 1.0;
    }

    private static boolean validEnchantmentId(Object value)
    {
        return value instanceof String id && id.indexOf(':') > 0 && !id.endsWith(":")
                && ResourceLocation.tryParse(id) != null;
    }

    public static boolean isCurseEaterExcluded(ResourceLocation id)
    {
        var excluded = CURSE_EATER_BLACKLIST.get();
        return id != null && !excluded.isEmpty() && excluded.contains(id.toString());
    }

    public static boolean commandsEnabled()
    {
        return ENABLE_COMMANDS.get();
    }

    public static boolean detailedLogsEnabled()
    {
        return ENABLE_DETAILED_LOGS.get();
    }

    public static String firstMob()
    {
        return ReversalSettings.boundedId(FIRST_MOB.get(), DEFAULT_FIRST_MOB);
    }

    public static double firstBaseChancePercent()
    {
        return FIRST_BASE_CHANCE_PERCENT.get();
    }

    public static double firstFailureBonusPercent()
    {
        return FIRST_FAILURE_BONUS_PERCENT.get();
    }

    public static int secondStartY()
    {
        return SECOND_START_Y.get();
    }

    public static int secondTargetY()
    {
        return SECOND_TARGET_Y.get();
    }

    public static String thirdEffect()
    {
        return ReversalSettings.boundedId(THIRD_EFFECT.get(), DEFAULT_THIRD_EFFECT);
    }

    public static double fourthMaxHealth()
    {
        return FOURTH_MAX_HEALTH.get();
    }

    public static String fourthEffect()
    {
        return ReversalSettings.boundedId(FOURTH_EFFECT.get(), DEFAULT_FOURTH_EFFECT);
    }

    public static String fourthMob()
    {
        return ReversalSettings.boundedId(FOURTH_MOB.get(), DEFAULT_FOURTH_MOB);
    }

    public static double fifthBaseChancePercent()
    {
        return FIFTH_BASE_CHANCE_PERCENT.get();
    }

    public static double fifthFailureBonusPercent()
    {
        return FIFTH_FAILURE_BONUS_PERCENT.get();
    }

    public static String fifthMob()
    {
        return ReversalSettings.boundedId(FIFTH_MOB.get(), DEFAULT_FIFTH_MOB);
    }

    public static int sixthExperience()
    {
        return SIXTH_EXPERIENCE.get();
    }

    public static double seventhBaseChancePercent()
    {
        return SEVENTH_BASE_CHANCE_PERCENT.get();
    }

    public static double seventhCurseBonusPercent()
    {
        return SEVENTH_CURSE_BONUS_PERCENT.get();
    }

    public static double seventhBaseChance()
    {
        return SEVENTH_BASE_CHANCE_PERCENT.get() / 100.0;
    }

    public static double seventhCurseBonus()
    {
        return SEVENTH_CURSE_BONUS_PERCENT.get() / 100.0;
    }
}
