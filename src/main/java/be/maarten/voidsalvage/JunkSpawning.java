package be.maarten.voidsalvage;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = VoidSalvage.MODID)
public final class JunkSpawning {
    private static final int GLOBAL_LIMIT = 512;
    private static final int ATTEMPTS = 8;
    private static final Set<FloatingJunk> ACTIVE = new HashSet<>();
    private static final Map<ServerPlayer, State> STATES = new WeakHashMap<>();

    public static final class State {
        int nextTick;
        String lastResult = "No attempt yet";
        double detectionMs = -1;
    }
    private JunkSpawning() {}

    public static State state(ServerPlayer player) { return STATES.computeIfAbsent(player, ignored -> new State()); }
    public static int activeFor(ServerPlayer player) {
        int count = 0;
        for (FloatingJunk junk : ACTIVE) if (player.getUUID().equals(junk.spawningPlayer())) count++;
        return count;
    }
    public static int nearby(ServerPlayer player) {
        int count = 0;
        for (FloatingJunk junk : ACTIVE) {
            if (junk.level() == player.level() && junk.distanceToSqr(player) <= 32 * 32) count++;
        }
        return count;
    }

    @SubscribeEvent public static void reload(AddServerReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath(VoidSalvage.MODID, "junk_pool"), new JunkPool());
    }
    @SubscribeEvent public static void leave(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof FloatingJunk junk && !event.getLevel().isClientSide()) ACTIVE.remove(junk);
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent event) { ACTIVE.clear(); STATES.clear(); HookSettingsPayload.clearServer(); JunkPoolPayload.clearServer(); SalvagerRecipesPayload.clearServer(); CrateRewardsPayload.clearServer(); }

    public static String eligibility(ServerPlayer player, VoidSalvageConfig.HookSettings settings) {
        if (!VoidSalvageLocations.isDimensionAllowed(player.level())) return "Dimension not allowed";
        if (activeFor(player) >= settings.maxJunk().get()) return "Player limit reached";
        if (ACTIVE.size() >= GLOBAL_LIMIT) return "Server limit reached";
        if (nearby(player) >= VoidSalvageConfig.AREA_LIMIT.get()) return "Area limit reached";
        if (JunkPool.size() == 0) return "Junk pool empty";
        return "Allowed";
    }

    @SubscribeEvent public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        HookSettingsPayload.syncIfChanged(player);
        JunkPoolPayload.syncIfChanged(player);
        SalvagerRecipesPayload.syncIfChanged(player);
        CrateRewardsPayload.syncIfChanged(player);
        if (!(player.getMainHandItem().getItem() instanceof SalvageHookItem hook)) return;
        State state = state(player);
        if (player.tickCount < state.nextTick) return;
        var settings = VoidSalvageConfig.forTier(hook.tier());
        state.nextTick = player.tickCount + settings.spawnInterval().get();
        state.detectionMs = -1;
        String reason = eligibility(player, settings);
        if (!reason.equals("Allowed")) { state.lastResult = reason; return; }
        var level = player.level();
        var random = player.getRandom();
        int radius = settings.spawnRadius().get();
        long start = System.nanoTime();
        String failure = "No suitable candidate";
        for (int i = 0; i < ATTEMPTS; i++) {
            int dx = random.nextInt(radius * 2 + 1) - radius;
            int dz = random.nextInt(radius * 2 + 1) - radius;
            int distance = dx * dx + dz * dz;
            if (distance < 4 || distance > radius * radius) continue;
            int maxDepth = Math.min(12, Math.max(8, settings.catchRange().get()));
            int y = Math.max(level.getMinY(), player.blockPosition().getY() - 8 - random.nextInt(maxDepth - 7));
            BlockPos pos = new BlockPos(player.blockPosition().getX() + dx, y, player.blockPosition().getZ() + dz);
            var result = VoidSalvageLocations.checkColumn(level, pos);
            if (result.result() != VoidSalvageLocations.Result.VALID) { failure = result.result().name(); continue; }
            var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk == null) { failure = "UNLOADED_CHUNK"; continue; }
            boolean clear = true;
            BlockPos.MutableBlockPos above = pos.mutable();
            for (int checkY = y + 1; checkY <= player.blockPosition().getY() + 1 && checkY <= level.getMaxY(); checkY++) {
                if (!chunk.getBlockState(above.setY(checkY)).isAir()) { clear = false; break; }
            }
            if (!clear) { failure = "Blocked upward path"; continue; }
            state.detectionMs = (System.nanoTime() - start) / 1_000_000.0;
            ItemStack stack = JunkSelection.choose(player.getY(), random);
            if (stack.isEmpty()) { state.lastResult = "No eligible junk rarity (check weights and height settings)"; return; }
            FloatingJunk junk = new FloatingJunk(VoidSalvage.FLOATING_JUNK.get(), level);
            junk.setSpawningPlayer(player.getUUID());
            junk.configureDespawn(player.getY(), settings.floatingHeight().get(), VoidSalvageConfig.WARNING_DURATION.get());
            junk.setItem(stack);
            junk.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            junk.setGlowingTag(true);
            if (level.addFreshEntity(junk)) { ACTIVE.add(junk); state.lastResult = "Spawned"; }
            else state.lastResult = "Spawn rejected by server";
            return;
        }
        state.detectionMs = (System.nanoTime() - start) / 1_000_000.0;
        state.lastResult = failure;
    }
}
