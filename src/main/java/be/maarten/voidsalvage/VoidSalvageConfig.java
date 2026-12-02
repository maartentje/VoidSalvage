package be.maarten.voidsalvage;

import java.util.List;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class VoidSalvageConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    static { BUILDER.translation("voidsalvage.configuration.general").push("general"); }
    public static final ModConfigSpec.BooleanValue GIVE_STARTER_HOOK = BUILDER.translation("voidsalvage.configuration.giveStarterHook")
            .comment("Give players a Crude Hook when they first join the world.").define("giveStarterHook", true);
    public static final ModConfigSpec.BooleanValue ENABLE_HOOK_DEBUG = BUILDER.translation("voidsalvage.configuration.enableHookDebug")
            .comment("Allow creative players to request hook diagnostics by left-clicking empty space.")
            .define("enableHookDebug", false);
    public static final ModConfigSpec.ConfigValue<List<? extends String>> ALLOWED_DIMENSIONS = BUILDER.translation("voidsalvage.configuration.allowedDimensions")
            .comment("Dimension IDs where void salvage location checks are allowed.")
            .defineListAllowEmpty("allowedDimensions", List.of("minecraft:overworld"), () -> "minecraft:overworld",
                    value -> value instanceof String name && Identifier.tryParse(name) != null && name.contains(":"));
    public record HookSettings(ModConfigSpec.IntValue catchRange, ModConfigSpec.IntValue spawnRadius,
                               ModConfigSpec.IntValue spawnInterval, ModConfigSpec.IntValue maxJunk,
                               ModConfigSpec.IntValue grappleCooldown, ModConfigSpec.IntValue floatingHeight, ModConfigSpec.IntValue retrievalDuration) {}

    static { BUILDER.pop(); BUILDER.translation("voidsalvage.configuration.hooks").push("hooks"); }
    public static final HookSettings CRUDE = hook("crude", 8, 6, 80, 5, 20, 6, 60);
    public static final HookSettings REINFORCED = hook("reinforced", 12, 10, 50, 8, 15, 10, 40);
    public static final HookSettings SUPERIOR = hook("superior", 16, 14, 30, 12, 10, 14, 20);
    static { BUILDER.pop(); BUILDER.translation("voidsalvage.configuration.junk").push("junk"); }
    public static final ModConfigSpec.IntValue MAX_LIFETIME = BUILDER.translation("voidsalvage.configuration.junkLifetime").comment("Maximum floating junk lifetime in ticks.").defineInRange("junkLifetime", 1200, 20, 72000);
    public static final ModConfigSpec.DoubleValue UPWARD_SPEED = BUILDER.translation("voidsalvage.configuration.junkUpwardSpeed").comment("Floating junk upward speed in blocks per second.").defineInRange("junkUpwardSpeed", 1.0, 0.0, 10.0);
    public static final ModConfigSpec.IntValue AREA_LIMIT = BUILDER.translation("voidsalvage.configuration.junkAreaLimit").comment("Maximum floating junk in a 32-block radius around a player.").defineInRange("junkAreaLimit", 32, 1, 512);
    public static final ModConfigSpec.IntValue WARNING_DURATION = BUILDER.translation("voidsalvage.configuration.junkWarningDuration").comment("Ticks spent rising in the despawn warning state.").defineInRange("junkWarningDuration", 60, 1, 72000);
    public record RarityWeights(ModConfigSpec.DoubleValue common, ModConfigSpec.DoubleValue uncommon,
                                ModConfigSpec.DoubleValue rare, ModConfigSpec.DoubleValue epic) {
        public double[] values() { return new double[]{common.get(), uncommon.get(), rare.get(), epic.get()}; }
    }
    public static final ModConfigSpec.IntValue SHALLOW_Y = BUILDER.translation("voidsalvage.configuration.shallowY")
            .comment("At or above this Y use shallow rarity weights; below it weights interpolate towards deep Y. Must be greater than deep Y.").defineInRange("shallowY", 128, -30000000, 30000000);
    public static final ModConfigSpec.IntValue DEEP_Y = BUILDER.translation("voidsalvage.configuration.deepY")
            .comment("At or below this Y use deep rarity weights. Must be less than shallow Y.").defineInRange("deepY", -59, -30000000, 30000000);
    public static final RarityWeights SHALLOW_WEIGHTS = weights("shallowWeights", 75, 20, 4, 1);
    public static final RarityWeights DEEP_WEIGHTS = weights("deepWeights", 25, 30, 30, 15);
    static { BUILDER.pop(); BUILDER.translation("voidsalvage.configuration.net").push("net"); }
    public static final ModConfigSpec.IntValue NET_MIN_INTERVAL = BUILDER.translation("voidsalvage.configuration.netMinInterval").comment("Minimum catch interval in ticks.").defineInRange("minCatchInterval", 60, 1, 72000);
    public static final ModConfigSpec.IntValue NET_MAX_INTERVAL = BUILDER.translation("voidsalvage.configuration.netMaxInterval").comment("Maximum catch interval in ticks; values below the minimum are treated as the minimum.").defineInRange("maxCatchInterval", 1200, 1, 72000);
    public static final ModConfigSpec.IntValue NET_CLEARANCE = BUILDER.translation("voidsalvage.configuration.netClearance").comment("Consecutive air blocks required below the hanging net.").defineInRange("netAirClearance", 5, 1, 256);
    static { BUILDER.pop(); BUILDER.translation("voidsalvage.configuration.salvager").push("salvager"); }
    public static final ModConfigSpec.IntValue SALVAGER_DURATION = BUILDER.translation("voidsalvage.configuration.salvagerDuration")
            .comment("Ticks required to process one item in any Salvager recipe. 20 ticks normally equal one second.")
            .defineInRange("processingDuration", 40, 1, 72000);
    static { BUILDER.pop(); BUILDER.translation("voidsalvage.configuration.receiver").push("receiver"); }
    public static final ModConfigSpec.IntValue RECEIVER_HORIZONTAL_RANGE = BUILDER.translation("voidsalvage.configuration.receiverHorizontalRange")
            .comment("Maximum horizontal distance at which the Salvage Receiver can connect to Salvage Nets.")
            .defineInRange("horizontalRange", 16, 1, 256);
    static { BUILDER.pop(); }
    public static int netMaxInterval() { return Math.max(NET_MIN_INTERVAL.get(), NET_MAX_INTERVAL.get()); }
    public static final ModConfigSpec SPEC = BUILDER.build();

    private static RarityWeights weights(String section, double common, double uncommon, double rare, double epic) {
        BUILDER.translation("voidsalvage.configuration." + section).comment("Relative rarity weights; zero disables that rarity at this endpoint.").push(section);
        var c = BUILDER.translation("voidsalvage.configuration.weightCommon").comment("Relative common rarity weight.").defineInRange("common", common, 0.0, 1000000000.0);
        var u = BUILDER.translation("voidsalvage.configuration.weightUncommon").comment("Relative uncommon rarity weight.").defineInRange("uncommon", uncommon, 0.0, 1000000000.0);
        var r = BUILDER.translation("voidsalvage.configuration.weightRare").comment("Relative rare rarity weight.").defineInRange("rare", rare, 0.0, 1000000000.0);
        var e = BUILDER.translation("voidsalvage.configuration.weightEpic").comment("Relative epic rarity weight.").defineInRange("epic", epic, 0.0, 1000000000.0);
        BUILDER.pop();
        return new RarityWeights(c, u, r, e);
    }

    private static HookSettings hook(String name, int range, int radius, int interval, int max, int cooldown, int height, int duration) {
        BUILDER.translation("voidsalvage.configuration." + name).comment("Temporary balance settings for the " + name + " hook.").push(name);
        ModConfigSpec.IntValue catchRange = BUILDER.translation("voidsalvage.configuration.catchRange").comment("Maximum retrieval range in blocks.").defineInRange("catchRange", range, 1, 64);
        ModConfigSpec.IntValue spawnRadius = BUILDER.translation("voidsalvage.configuration.spawnRadius").comment("Maximum horizontal spawn radius in blocks.").defineInRange("spawnRadius", radius, 2, 32);
        ModConfigSpec.IntValue spawnInterval = BUILDER.translation("voidsalvage.configuration.spawnInterval").comment("Ticks between spawn attempts.").defineInRange("spawnInterval", interval, 1, 72000);
        ModConfigSpec.IntValue maxJunk = BUILDER.translation("voidsalvage.configuration.maxJunk").comment("Maximum active junk associated with one player.").defineInRange("maxJunk", max, 1, 256);
        ModConfigSpec.IntValue grappleCooldown = BUILDER.translation("voidsalvage.configuration.grappleCooldown").comment("Cooldown in ticks after a successful retrieval.").defineInRange("grappleCooldown", cooldown, 0, 72000);
        ModConfigSpec.IntValue floatingHeight = BUILDER.translation("voidsalvage.configuration.floatingHeight").comment("Blocks above the spawning player's Y before the warning begins.").defineInRange("floatingHeight", height, 0, 128);
        ModConfigSpec.IntValue retrievalDuration = BUILDER.translation("voidsalvage.configuration.retrievalDuration").comment("Ticks the hook must be held to retrieve junk.").defineInRange("retrievalDuration", duration, 2, 72000);
        BUILDER.pop();
        return new HookSettings(catchRange, spawnRadius, spawnInterval, maxJunk, grappleCooldown, floatingHeight, retrievalDuration);
    }

    public static HookSettings forTier(SalvageHookItem.Tier tier) {
        return switch (tier) { case CRUDE -> CRUDE; case REINFORCED -> REINFORCED; case SUPERIOR -> SUPERIOR; };
    }

    private VoidSalvageConfig() {}
}
