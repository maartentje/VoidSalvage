package be.maarten.voidsalvage;

import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record HookDebugPayload() implements CustomPacketPayload {
    public static final HookDebugPayload INSTANCE = new HookDebugPayload();
    public static final Type<HookDebugPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(VoidSalvage.MODID, "hook_debug"));
    private static final Map<ServerPlayer, Long> LAST_REQUEST = new WeakHashMap<>();
    private static final long COOLDOWN_NANOS = 1_000_000_000L;

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, StreamCodec.unit(INSTANCE), HookDebugPayload::handle);
    }

    @Override
    public Type<HookDebugPayload> type() { return TYPE; }

    private static void handle(HookDebugPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        if (!VoidSalvageConfig.ENABLE_HOOK_DEBUG.get() || !player.isCreative() || !(player.getMainHandItem().getItem() instanceof SalvageHookItem hook)) return;
        long now = System.nanoTime();
        Long previous = LAST_REQUEST.get(player);
        if (previous != null && now - previous < COOLDOWN_NANOS) return;
        LAST_REQUEST.put(player, now);

        var level = player.level();
        long start = System.nanoTime();
        var scan = VoidSalvageLocations.scanNearby(level, player.blockPosition());
        double milliseconds = (System.nanoTime() - start) / 1_000_000.0;
        boolean allowed = VoidSalvageLocations.isDimensionAllowed(level);
        var settings = VoidSalvageConfig.forTier(hook.tier());
        var loot = JunkSelection.distribution(player.getY(), JunkPool.snapshot());
        player.sendSystemMessage(Component.literal(String.format(Locale.ROOT, "Salvage Y: %.2f | depth: %s | definitions: %d", player.getY(),
                Double.isNaN(loot.depth()) ? "invalid thresholds" : String.format(Locale.ROOT, "%.3f", loot.depth()), JunkPool.size())).withStyle(ChatFormatting.GRAY));
        player.sendSystemMessage(Component.literal(String.format(Locale.ROOT, "Rarities: Common %.2f%% (%d) | Uncommon %.2f%% (%d) | Rare %.2f%% (%d) | Epic %.2f%% (%d)",
                loot.probabilities()[0] * 100, loot.counts()[0], loot.probabilities()[1] * 100, loot.counts()[1],
                loot.probabilities()[2] * 100, loot.counts()[2], loot.probabilities()[3] * 100, loot.counts()[3])).withStyle(ChatFormatting.GRAY));
        var retrieval = HookRetrieval.state(player);
        var session = retrieval.session;
        player.sendSystemMessage(Component.literal("Retrieval duration: " + settings.retrievalDuration().get() + " ticks | active: " + (session != null) + " | last: " + retrieval.lastResult).withStyle(ChatFormatting.GRAY));
        if (session != null) {
            player.sendSystemMessage(Component.literal("Retrieval target: ").withStyle(ChatFormatting.GRAY).append(session.target.item().getHoverName())
                    .append(Component.literal(" | progress: " + session.elapsed + "/" + session.duration + " ticks | phase: " + session.phase() + " | locked: " + (session.target.retrieverId() == player.getId())).withStyle(ChatFormatting.GRAY)));
        }
        var spawning = JunkSpawning.state(player);
        String eligibility = JunkSpawning.eligibility(player, settings);
        if (eligibility.equals("Allowed") && player.tickCount < spawning.nextTick) eligibility = "Spawn cooldown";
        player.sendSystemMessage(Component.literal("[Void Salvage] ").withStyle(ChatFormatting.GRAY)
                .append(player.getMainHandItem().getHoverName()).append(Component.literal(" — tier: " + hook.tier().name()).withStyle(ChatFormatting.GRAY)));
        player.sendSystemMessage(Component.literal("Catch range: " + settings.catchRange().get() + " | spawn radius: " + settings.spawnRadius().get() + " | interval: " + settings.spawnInterval().get() + " ticks | grapple cooldown: " + settings.grappleCooldown().get() + " ticks").withStyle(ChatFormatting.GRAY));
        player.sendSystemMessage(Component.literal("Warning height: +" + settings.floatingHeight().get() + " blocks | warning duration: " + VoidSalvageConfig.WARNING_DURATION.get() + " ticks (captured at spawn)").withStyle(ChatFormatting.GRAY));
        var nearbyJunk = JunkTargeting.nearby(player, 32).stream().filter(junk -> JunkTargeting.distance(player, junk) <= 32).toList();
        long withinRange = JunkTargeting.nearby(player, settings.catchRange().get()).stream().filter(junk -> JunkTargeting.distance(player, junk) <= settings.catchRange().get()).count();
        var target = JunkTargeting.findTarget(player, settings.catchRange().get());
        player.sendSystemMessage(Component.literal("Server: nearby (32 blocks): " + nearbyJunk.size() + " | within catch range: " + withinRange).withStyle(ChatFormatting.GRAY));
        if (target == null) {
            player.sendSystemMessage(Component.literal("Server target: none (client outline is calculated locally)").withStyle(ChatFormatting.GRAY));
        } else {
            player.sendSystemMessage(Component.literal("Server target: ").withStyle(ChatFormatting.GRAY).append(target.item().getHoverName())
                    .append(Component.literal(String.format(Locale.ROOT, " | %.1f blocks | lifetime: %d ticks | warning: %s%s (client outline is calculated locally)",
                            JunkTargeting.distance(player, target), target.lifetimeTicksRemaining(), target.isWarning() ? "yes" : "no",
                            target.isWarning() ? ", " + target.warningTicksRemaining() + " ticks left" : "")).withStyle(ChatFormatting.GRAY)));
        }
        player.sendSystemMessage(Component.literal("Active junk: " + JunkSpawning.activeFor(player) + "/" + settings.maxJunk().get() + " | pool entries: " + JunkPool.size() + " | eligibility before location check: " + eligibility).withStyle(eligibility.equals("Allowed") ? ChatFormatting.GREEN : ChatFormatting.RED));
        player.sendSystemMessage(Component.literal("Last attempt: " + spawning.lastResult + " | attempt detection: " + (spawning.detectionMs < 0 ? "Not measured" : String.format(Locale.ROOT, "%.3f ms", spawning.detectionMs))).withStyle(ChatFormatting.GRAY));
        player.sendSystemMessage(Component.literal("Dimension: " + level.dimension().identifier() + " | allowed: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(allowed ? "yes" : "no").withStyle(allowed ? ChatFormatting.GREEN : ChatFormatting.RED)));
        player.sendSystemMessage(Component.literal(String.format(Locale.ROOT, "Position: %.1f, %.1f, %.1f | minimum Y: %d", player.getX(), player.getY(), player.getZ(), level.getMinY())).withStyle(ChatFormatting.GRAY));
        player.sendSystemMessage(Component.literal("Suitable location found: " + (!allowed ? "not checked" : scan.valid() > 0 ? "yes" : "no") + " | sample radius: " + VoidSalvageLocations.DETECTION_RADIUS + " blocks").withStyle(scan.valid() > 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
        player.sendSystemMessage(Component.literal("Candidates: " + scan.checked() + " | valid: " + scan.valid() + " | blocked: " + scan.results().getOrDefault(VoidSalvageLocations.Result.BLOCKED_COLUMN, 0) + " | unloaded: " + scan.results().getOrDefault(VoidSalvageLocations.Result.UNLOADED_CHUNK, 0)).withStyle(ChatFormatting.GRAY));
        StringBuilder reasons = new StringBuilder();
        for (var result : VoidSalvageLocations.Result.values()) {
            if (result != VoidSalvageLocations.Result.VALID && scan.results().containsKey(result)) {
                if (!reasons.isEmpty()) reasons.append(", ");
                reasons.append(result.name().toLowerCase(Locale.ROOT).replace('_', ' ')).append(": ").append(scan.results().get(result));
            }
        }
        if (!reasons.isEmpty()) player.sendSystemMessage(Component.literal("Rejected: " + reasons).withStyle(ChatFormatting.RED));
        player.sendSystemMessage(Component.literal(String.format(Locale.ROOT, "Detection: %.3f ms | heightmap checks: %d | block checks: %d", milliseconds, scan.heightmapChecks(), scan.blockChecks())).withStyle(ChatFormatting.GRAY));
    }
}
