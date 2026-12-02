package be.maarten.voidsalvage;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Server session state, used only for rendering on clients. */
public record HookGlintPayload(int playerId, boolean active) implements CustomPacketPayload {
    public static final Type<HookGlintPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(VoidSalvage.MODID, "hook_glint"));
    private static final Set<Integer> CLIENT_ACTIVE = new HashSet<>();
    private static final StreamCodec<RegistryFriendlyByteBuf, HookGlintPayload> CODEC = StreamCodec.of(
            (buffer, value) -> { buffer.writeVarInt(value.playerId); buffer.writeBoolean(value.active); },
            buffer -> new HookGlintPayload(buffer.readVarInt(), buffer.readBoolean()));

    @Override public Type<HookGlintPayload> type() { return TYPE; }
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (payload, context) -> {
            if (payload.active) CLIENT_ACTIVE.add(payload.playerId);
            else CLIENT_ACTIVE.remove(payload.playerId);
        });
    }
    public static boolean isClientActive(int id) { return CLIENT_ACTIVE.contains(id); }
    public static void clearClient() { CLIENT_ACTIVE.clear(); }
    public static void broadcast(ServerPlayer player, boolean active) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new HookGlintPayload(player.getId(), active));
    }
    public static void send(ServerPlayer viewer, ServerPlayer player, boolean active) {
        PacketDistributor.sendToPlayer(viewer, new HookGlintPayload(player.getId(), active));
    }
}
