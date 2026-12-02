package be.maarten.voidsalvage;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Server-to-client display settings. Never used by server gameplay decisions. */
public record HookSettingsPayload(View crude, View reinforced, View superior, int netClearance, int receiverRange) implements CustomPacketPayload {
    public record View(int range, int interval, int maxJunk, int duration) {}
    public static final Type<HookSettingsPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(VoidSalvage.MODID, "hook_settings"));
    private static final Map<ServerPlayer, HookSettingsPayload> LAST_SENT = new WeakHashMap<>();
    private static volatile HookSettingsPayload clientSettings;
    private static final StreamCodec<RegistryFriendlyByteBuf, HookSettingsPayload> CODEC = StreamCodec.of(
            (buffer, value) -> { write(buffer, value.crude); write(buffer, value.reinforced); write(buffer, value.superior); buffer.writeVarInt(value.netClearance); buffer.writeVarInt(value.receiverRange); },
            buffer -> new HookSettingsPayload(read(buffer), read(buffer), read(buffer), buffer.readVarInt(), buffer.readVarInt()));

    private static void write(RegistryFriendlyByteBuf buffer, View view) {
        buffer.writeVarInt(view.range); buffer.writeVarInt(view.interval); buffer.writeVarInt(view.maxJunk); buffer.writeVarInt(view.duration);
    }
    private static View read(RegistryFriendlyByteBuf buffer) {
        return new View(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
    }
    private static View view(VoidSalvageConfig.HookSettings s) {
        return new View(s.catchRange().get(), s.spawnInterval().get(), s.maxJunk().get(), s.retrievalDuration().get());
    }
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("2").playToClient(TYPE, CODEC, (payload, context) -> clientSettings = payload);
    }
    @Override public Type<HookSettingsPayload> type() { return TYPE; }
    public static void syncIfChanged(ServerPlayer player) {
        if (LAST_SENT.containsKey(player) && player.tickCount % 20 != 0) return;
        var current = new HookSettingsPayload(view(VoidSalvageConfig.CRUDE), view(VoidSalvageConfig.REINFORCED), view(VoidSalvageConfig.SUPERIOR), VoidSalvageConfig.NET_CLEARANCE.get(), VoidSalvageConfig.RECEIVER_HORIZONTAL_RANGE.get());
        if (!current.equals(LAST_SENT.get(player))) {
            PacketDistributor.sendToPlayer(player, current);
            LAST_SENT.put(player, current);
        }
    }
    public static void clearClient() { clientSettings = null; }
    public static void clearServer() { LAST_SENT.clear(); }
    public static Integer clientNetClearance() { HookSettingsPayload settings = clientSettings; return settings == null ? null : settings.netClearance; }
    public static Integer clientReceiverRange() { HookSettingsPayload settings = clientSettings; return settings == null ? null : settings.receiverRange; }
    public static View clientView(SalvageHookItem.Tier tier) {
        HookSettingsPayload settings = clientSettings;
        if (settings == null) return null;
        return switch (tier) { case CRUDE -> settings.crude; case REINFORCED -> settings.reinforced; case SUPERIOR -> settings.superior; };
    }
}
