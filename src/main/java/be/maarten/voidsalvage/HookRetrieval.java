package be.maarten.voidsalvage;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** All session, ownership, movement and reward decisions run on the server thread. */
@EventBusSubscriber(modid = VoidSalvage.MODID)
public final class HookRetrieval {
    public static final class State {
        boolean held;
        int nextAttempt;
        String lastResult = "No attempt yet";
        Session session;
    }
    public static final class Session {
        final ItemStack hook;
        final FloatingJunk target;
        final int duration;
        final int range;
        final int cooldown;
        final int ownerId;
        final UUID ownerUUID;
        Vec3 pullStart;
        int elapsed;
        Session(ItemStack hook, FloatingJunk target, int duration, int range, int cooldown, int ownerId, UUID ownerUUID) {
            this.hook = hook; this.target = target; this.duration = duration; this.range = range; this.cooldown = cooldown; this.ownerId = ownerId; this.ownerUUID = ownerUUID;
        }
        public String phase() { return elapsed <= (duration + 1) / 2 ? "Connecting" : "Retrieving"; }
    }
    private static final Map<ServerPlayer, State> STATES = new WeakHashMap<>();
    private HookRetrieval() {}
    public static State state(ServerPlayer player) { return STATES.computeIfAbsent(player, ignored -> new State()); }

    public static void begin(ServerPlayer player, ItemStack stack, SalvageHookItem hook) {
        State state = state(player);
        if (state.held) return;
        state.held = true;
        if (player.tickCount < state.nextAttempt) { state.lastResult = "Attempt rate limited"; return; }
        state.nextAttempt = player.tickCount + 4;
        if (player.getCooldowns().isOnCooldown(stack)) { state.lastResult = "Hook on cooldown"; return; }
        var settings = VoidSalvageConfig.forTier(hook.tier());
        FloatingJunk target = JunkTargeting.findTarget(player, settings.catchRange().get());
        if (target == null) { state.lastResult = "No available target"; return; }
        if (target.lifetimeExpired()) { target.discard(); state.lastResult = "Target expired"; return; }
        state.session = new Session(stack, target, settings.retrievalDuration().get(), settings.catchRange().get(), settings.grappleCooldown().get(), player.getId(), player.getUUID());
        target.beginRetrieval(player.getId(), state.session.duration);
        HookGlintPayload.broadcast(player, true);
        state.lastResult = "Connecting";
    }

    public static void release(ServerPlayer player) {
        State state = state(player);
        state.held = false;
        cancel(state, "Released");
    }
    private static void cancel(State state, String reason) {
        if (state.session == null) return;
        Session session = state.session;
        state.session = null;
        state.lastResult = reason;
        if (session.target.level() instanceof ServerLevel level) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(session.ownerUUID);
            if (player != null) HookGlintPayload.broadcast(player, false);
        }
        if (!session.target.isRemoved()) session.target.releaseRetrieval(session.ownerId);
    }

    @SubscribeEvent public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        State state = STATES.get(player);
        if (state == null || state.session == null) return;
        Session session = state.session;
        FloatingJunk target = session.target;
        if (!player.isAlive() || player.hasDisconnected() || target.isRemoved() || player.level() != target.level()) { cancel(state, "Player or target unavailable"); return; }
        if (!player.isUsingItem() || player.getUsedItemHand() != InteractionHand.MAIN_HAND || player.getMainHandItem() != session.hook) { cancel(state, "Hook changed or use stopped"); return; }
        if (target.retrieverId() != player.getId()) { cancel(state, "Target lock lost"); return; }
        if (JunkTargeting.distance(player, target) > session.range) { cancel(state, "Out of range"); return; }
        if (!JunkTargeting.clearPath(player, player.getEyePosition(), JunkTargeting.center(target))) { cancel(state, "Connection obstructed or chunk unloaded"); return; }

        session.elapsed++;
        int connectTicks = (session.duration + 1) / 2;
        if (session.elapsed > connectTicks) {
            if (session.pullStart == null) { session.pullStart = target.position(); target.setRetrieval(player.getId(), 2); }
            double progress = (double) (session.elapsed - connectTicks) / (session.duration - connectTicks);
            Vec3 destination = player.getEyePosition().add(0, -target.getBbHeight() * 0.5, 0);
            Vec3 next = session.pullStart.lerp(destination, progress);
            Vec3 movement = next.subtract(target.position());
            var box = target.getBoundingBox().move(movement);
            var chunks = player.level().getChunkSource();
            if (chunks.getChunkNow(((int) Math.floor(box.minX)) >> 4, ((int) Math.floor(box.minZ)) >> 4) == null ||
                chunks.getChunkNow(((int) Math.floor(box.maxX)) >> 4, ((int) Math.floor(box.maxZ)) >> 4) == null ||
                chunks.getChunkNow(((int) Math.floor(box.minX)) >> 4, ((int) Math.floor(box.maxZ)) >> 4) == null ||
                chunks.getChunkNow(((int) Math.floor(box.maxX)) >> 4, ((int) Math.floor(box.minZ)) >> 4) == null ||
                !JunkTargeting.clearPath(player, JunkTargeting.center(target), next.add(0, target.getBbHeight() * 0.5, 0)) ||
                !player.level().noBlockCollision(target, box) || !player.level().noBorderCollision(target, box)) { cancel(state, "Retrieval path blocked"); return; }
            target.setPos(next);
        }
        if (session.elapsed < session.duration) return;
        ItemStack reward = target.item().copy();
        state.session = null;
        state.lastResult = "Collected";
        HookGlintPayload.broadcast(player, false);
        target.discard();
        if (!reward.isEmpty()) {
            VoidSalvage.JUNK_RETRIEVED.get().trigger(player);
            if (JunkPool.snapshot().getOrDefault(JunkRarity.EPIC, java.util.List.of()).contains(reward.getItem())) {
                VoidSalvage.EPIC_JUNK_RETRIEVED.get().trigger(player);
            }
            player.getInventory().placeItemBackInInventory(reward);
        }
        if (session.cooldown > 0) player.getCooldowns().addCooldown(session.hook, session.cooldown);
        player.playSound(SoundEvents.ITEM_PICKUP, 0.3F, 1.2F);
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) { State state = STATES.remove(player); if (state != null) cancel(state, "Disconnected"); }
    }
    @SubscribeEvent public static void startTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof ServerPlayer target) {
            State state = STATES.get(target);
            if (state != null && state.session != null) HookGlintPayload.send(viewer, target, true);
        }
    }
    @SubscribeEvent public static void stopTracking(PlayerEvent.StopTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof ServerPlayer target) {
            State state = STATES.get(target);
            if (state != null && state.session != null) HookGlintPayload.send(viewer, target, false);
        }
    }
    @SubscribeEvent public static void leave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof FloatingJunk)) return;
        for (State state : STATES.values()) {
            if (state.session != null && state.session.target == event.getEntity()) cancel(state, "Target removed");
        }
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent event) {
        for (State state : STATES.values()) cancel(state, "Server stopped");
        STATES.clear();
    }
}
