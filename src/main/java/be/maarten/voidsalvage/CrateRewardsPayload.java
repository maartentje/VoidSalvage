package be.maarten.voidsalvage;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.slf4j.Logger;

/** Display-only, conservative enumeration of item and tag entries in loaded loot tables. */
public record CrateRewardsPayload(List<Entry> crates) implements CustomPacketPayload {
    public record Detail(String weight, String quantity) {}
    public record Entry(Identifier crate, List<Identifier> items, boolean incomplete, String rolls, Map<Identifier, Detail> details) {}
    public static final Type<CrateRewardsPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(VoidSalvage.MODID, "crate_rewards"));
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<ServerPlayer, HolderLookup.Provider> SENT = new WeakHashMap<>();
    private static HolderLookup.Provider cachedLookup;
    private static CrateRewardsPayload cached;
    private static volatile CrateRewardsPayload client;
    private static Runnable changed = () -> {};
    private static final StreamCodec<RegistryFriendlyByteBuf, CrateRewardsPayload> CODEC = StreamCodec.of(
            (buf, value) -> {
                buf.writeVarInt(value.crates.size());
                for (Entry entry : value.crates) {
                    buf.writeUtf(entry.crate.toString()); buf.writeBoolean(entry.incomplete); buf.writeUtf(entry.rolls); buf.writeVarInt(entry.items.size());
                    for (Identifier item : entry.items) {
                        buf.writeUtf(item.toString()); Detail detail = entry.details.getOrDefault(item, new Detail("", ""));
                        buf.writeUtf(detail.weight); buf.writeUtf(detail.quantity);
                    }
                }
            },
            buf -> {
                int count = buf.readVarInt();
                if (count < 0 || count > 1000) throw new IllegalArgumentException("Invalid crate count");
                List<Entry> crates = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    Identifier crate = Identifier.parse(buf.readUtf()); boolean incomplete = buf.readBoolean(); String rolls = buf.readUtf(); int size = buf.readVarInt();
                    if (size < 0 || size > 100000) throw new IllegalArgumentException("Invalid crate reward count");
                    List<Identifier> items = new ArrayList<>();
                    Map<Identifier, Detail> details = new java.util.HashMap<>();
                    for (int j = 0; j < size; j++) { Identifier item = Identifier.parse(buf.readUtf()); items.add(item); details.put(item, new Detail(buf.readUtf(), buf.readUtf())); }
                    crates.add(new Entry(crate, List.copyOf(items), incomplete, rolls, Map.copyOf(details)));
                }
                return new CrateRewardsPayload(List.copyOf(crates));
            });
    public static void register(RegisterPayloadHandlersEvent event) { event.registrar("2").playToClient(TYPE, CODEC, (payload, context) -> { client = payload; changed.run(); }); }
    @Override public Type<CrateRewardsPayload> type() { return TYPE; }
    public static CrateRewardsPayload clientSnapshot() { return client; }
    public static void onClientChanged(Runnable callback) { changed = callback; }
    public static void clearClient() { client = null; changed.run(); }
    public static void clearServer() { SENT.clear(); cachedLookup = null; cached = null; }

    public static void syncIfChanged(ServerPlayer player) {
        if (SENT.containsKey(player) && player.tickCount % 20 != 0) return;
        HolderLookup.Provider lookup = player.level().getServer().reloadableRegistries().lookup();
        if (SENT.get(player) == lookup) return;
        if (cachedLookup != lookup) { cached = build(lookup); cachedLookup = lookup; }
        PacketDistributor.sendToPlayer(player, cached);
        SENT.put(player, lookup);
    }
    static CrateRewardsPayload build(HolderLookup.Provider lookup) {
        List<Entry> result = new ArrayList<>();
        for (var registered : VoidSalvage.SUPPLY_CRATES) {
            SupplyCrateItem crate = registered.get();
            Set<Identifier> items = new LinkedHashSet<>();
            boolean[] incomplete = {false};
            var details = new java.util.HashMap<Identifier, Detail>();
            String rolls = "";
            try {
                collectTable(lookup, crate.lootTable(), new java.util.HashSet<>(), items, incomplete);
                var table = lookup.lookup(Registries.LOOT_TABLE).flatMap(registry -> registry.get(crate.lootTable()));
                if (table.isPresent() && table.get().value() != LootTable.EMPTY) {
                    var json = LootTable.DIRECT_CODEC.encodeStart(lookup.createSerializationContext(JsonOps.INSTANCE), table.get().value()).result();
                    if (json.isPresent() && json.get().isJsonObject()) rolls = readDetails(json.get().getAsJsonObject(), details);
                }
            } catch (RuntimeException exception) {
                LOGGER.warn("Cannot enumerate crate loot table {}", crate.lootTable().identifier(), exception);
                incomplete[0] = true;
            }
            result.add(new Entry(BuiltInRegistries.ITEM.getKey(crate), List.copyOf(items), incomplete[0], rolls, Map.copyOf(details)));
        }
        return new CrateRewardsPayload(List.copyOf(result));
    }
    // Report exact simple pool metadata only; complex functions and providers remain unknown.
    static String readDetails(JsonObject table, Map<Identifier, Detail> details) {
        if (!table.has("pools") || !table.get("pools").isJsonArray() || table.getAsJsonArray("pools").size() != 1) return "";
        JsonObject pool = table.getAsJsonArray("pools").get(0).getAsJsonObject();
        String rolls = range(pool.get("rolls"));
        if (pool.has("bonus_rolls") && !range(pool.get("bonus_rolls")).equals("0")) rolls = "";
        if (pool.has("conditions") && !pool.getAsJsonArray("conditions").isEmpty()) rolls = "";
        if (!pool.has("entries") || !pool.get("entries").isJsonArray()) return rolls;
        boolean outerFunctions = table.has("functions") && !table.getAsJsonArray("functions").isEmpty()
                || pool.has("functions") && !pool.getAsJsonArray("functions").isEmpty();
        Set<Identifier> duplicates = new java.util.HashSet<>();
        boolean complexEntries = false;
        for (JsonElement element : pool.getAsJsonArray("entries")) {
            if (!element.isJsonObject()) { complexEntries = true; continue; }
            JsonObject entry = element.getAsJsonObject();
            if (!entry.has("type") || !entry.get("type").getAsString().equals("minecraft:item") || !entry.has("name")) {
                if (!entry.has("type") || !entry.get("type").getAsString().equals("minecraft:empty")) complexEntries = true;
                continue;
            }
            Identifier id = Identifier.tryParse(entry.get("name").getAsString());
            if (id == null) continue;
            String weight = entry.has("weight") ? entry.get("weight").getAsString() : "1";
            String quantity = outerFunctions ? "" : "1";
            if (!outerFunctions && entry.has("functions")) {
                var functions = entry.getAsJsonArray("functions");
                if (functions.size() == 1 && functions.get(0).isJsonObject()) {
                    JsonObject function = functions.get(0).getAsJsonObject();
                    if (function.has("function") && function.get("function").getAsString().equals("minecraft:set_count")
                            && (!function.has("conditions") || function.getAsJsonArray("conditions").isEmpty())) {
                        quantity = range(function.get("count"));
                        if (function.has("add") && function.get("add").getAsBoolean()) quantity = "";
                    } else quantity = "";
                } else if (!functions.isEmpty()) quantity = "";
            }
            if (details.containsKey(id)) duplicates.add(id); else details.put(id, new Detail(weight, quantity));
        }
        if (complexEntries) details.clear();
        for (Identifier id : duplicates) details.put(id, new Detail("", ""));
        return rolls;
    }
    private static String range(JsonElement value) {
        if (value == null) return "";
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) return value.getAsBigDecimal().stripTrailingZeros().toPlainString();
        if (!value.isJsonObject()) return "";
        JsonObject object = value.getAsJsonObject();
        if (!object.has("type")) return "";
        String type = object.get("type").getAsString();
        if (type.equals("minecraft:constant")) return range(object.get("value"));
        if (!type.equals("minecraft:uniform")) return "";
        String min = range(object.get("min")), max = range(object.get("max"));
        if (min.isEmpty() || max.isEmpty()) return "";
        return min.equals(max) ? min : min + "–" + max;
    }
    private static void collectTable(HolderLookup.Provider lookup, ResourceKey<LootTable> key, Set<ResourceKey<LootTable>> visited, Set<Identifier> items, boolean[] incomplete) {
        if (!visited.add(key)) { incomplete[0] = true; return; }
        var table = lookup.lookup(Registries.LOOT_TABLE).flatMap(registry -> registry.get(key));
        if (table.isEmpty() || table.get().value() == LootTable.EMPTY) { incomplete[0] = true; return; }
        var encoded = LootTable.DIRECT_CODEC.encodeStart(lookup.createSerializationContext(JsonOps.INSTANCE), table.get().value());
        encoded.error().ifPresent(error -> LOGGER.warn("Cannot enumerate crate loot table {}: {}", key.identifier(), error.message()));
        if (encoded.result().isEmpty()) { incomplete[0] = true; return; }
        collectNode(lookup, encoded.result().get(), visited, items, incomplete);
    }
    private static void collectNode(HolderLookup.Provider lookup, JsonElement node, Set<ResourceKey<LootTable>> visited, Set<Identifier> items, boolean[] incomplete) {
        if (node.isJsonArray()) { node.getAsJsonArray().forEach(child -> collectNode(lookup, child, visited, items, incomplete)); return; }
        if (!node.isJsonObject()) return;
        JsonObject object = node.getAsJsonObject();
        if (object.has("entries")) collectNode(lookup, object.get("entries"), visited, items, incomplete);
        if (object.has("pools")) collectNode(lookup, object.get("pools"), visited, items, incomplete);
        if (object.has("children")) collectNode(lookup, object.get("children"), visited, items, incomplete);
        checkFunctions(object, incomplete);
        if (!object.has("type") || !object.get("type").isJsonPrimitive()) return;
        String type = object.get("type").getAsString();
        if (type.equals("minecraft:item") && object.has("name")) {
            Identifier id = Identifier.tryParse(object.get("name").getAsString());
            if (id != null && BuiltInRegistries.ITEM.containsKey(id)) items.add(id); else incomplete[0] = true;
        } else if (type.equals("minecraft:tag") && object.has("name")) {
            Identifier id = Identifier.tryParse(object.get("name").getAsString());
            if (id == null) incomplete[0] = true;
            else BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, id)).forEach(holder -> items.add(BuiltInRegistries.ITEM.getKey(holder.value())));
        } else if (type.equals("minecraft:loot_table") && object.has("value")) {
            JsonElement value = object.get("value");
            if (value.isJsonObject()) collectNode(lookup, value, visited, items, incomplete);
            else {
                Identifier id = Identifier.tryParse(value.getAsString());
                if (id == null) incomplete[0] = true;
                else collectTable(lookup, ResourceKey.create(Registries.LOOT_TABLE, id), visited, items, incomplete);
            }
        } else if (!type.equals("minecraft:chest") && !type.equals("minecraft:empty") && !type.equals("minecraft:group")
                && !type.equals("minecraft:alternatives") && !type.equals("minecraft:sequence")) incomplete[0] = true;
    }
    private static void checkFunctions(JsonObject object, boolean[] incomplete) {
        // Count-only functions do not change the displayed item; arbitrary functions can.
        if (object.has("functions")) {
            JsonElement functions = object.get("functions");
            if (!functions.isJsonArray()) incomplete[0] = true;
            else for (JsonElement function : functions.getAsJsonArray()) {
                if (!function.isJsonObject() || !function.getAsJsonObject().has("function") ||
                        !function.getAsJsonObject().get("function").getAsString().equals("minecraft:set_count")) incomplete[0] = true;
            }
        }
    }
}
