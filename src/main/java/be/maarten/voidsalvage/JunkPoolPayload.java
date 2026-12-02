package be.maarten.voidsalvage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Display-only copy of the authoritative server pool. */
public record JunkPoolPayload(List<Entry> entries) implements CustomPacketPayload {
    public record Entry(Identifier item, JunkRarity rarity) {}
    public static final Type<JunkPoolPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(VoidSalvage.MODID, "junk_pool"));
    private static final Map<ServerPlayer, JunkPoolPayload> LAST_SENT = new WeakHashMap<>();
    private static volatile JunkPoolPayload client;
    private static Runnable clientChanged = () -> {};
    private static final StreamCodec<RegistryFriendlyByteBuf, JunkPoolPayload> CODEC = StreamCodec.of(
        (buf, payload) -> {
            buf.writeVarInt(payload.entries.size());
            for (Entry entry : payload.entries) { buf.writeUtf(entry.item.toString()); buf.writeVarInt(entry.rarity.ordinal()); }
        },
        buf -> {
            int count = buf.readVarInt();
            if (count < 0 || count > 100000) throw new IllegalArgumentException("Invalid junk pool size");
            List<Entry> entries = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                Identifier id = Identifier.parse(buf.readUtf());
                int rarity = buf.readVarInt();
                if (rarity < 0 || rarity >= JunkRarity.values().length) throw new IllegalArgumentException("Invalid junk rarity");
                entries.add(new Entry(id, JunkRarity.values()[rarity]));
            }
            return new JunkPoolPayload(List.copyOf(entries));
        });

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("2").playToClient(TYPE, CODEC, (payload, context) -> { client = payload; clientChanged.run(); });
    }
    @Override public Type<JunkPoolPayload> type() { return TYPE; }
    public static JunkPoolPayload clientSnapshot() { return client; }
    public static void clearClient() { client = null; clientChanged.run(); }
    public static void onClientChanged(Runnable callback) { clientChanged = callback; }
    public static void clearServer() { LAST_SENT.clear(); }
    public static void syncIfChanged(ServerPlayer player) {
        if (LAST_SENT.containsKey(player) && player.tickCount % 20 != 0) return;
        List<Entry> entries = new ArrayList<>();
        var pools = JunkPool.snapshot();
        for (JunkRarity rarity : JunkRarity.values())
            for (var item : pools.getOrDefault(rarity, List.of())) entries.add(new Entry(BuiltInRegistries.ITEM.getKey(item), rarity));
        entries.sort(java.util.Comparator.comparing(Entry::rarity).thenComparing(entry -> entry.item().toString()));
        var payload = new JunkPoolPayload(List.copyOf(entries));
        if (!payload.equals(LAST_SENT.get(player))) { PacketDistributor.sendToPlayer(player, payload); LAST_SENT.put(player, payload); }
    }
}
