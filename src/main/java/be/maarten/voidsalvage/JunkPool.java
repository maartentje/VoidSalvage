package be.maarten.voidsalvage;

import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;

/** Datapack definitions are resolved once per reload, not during spawn attempts. */
public final class JunkPool extends SimplePreparableReloadListener<Map<JunkRarity, List<Item>>> {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static volatile Map<JunkRarity, List<Item>> pools = Map.of();

    @Override protected Map<JunkRarity, List<Item>> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<JunkRarity, List<Item>> found = new EnumMap<>(JunkRarity.class);
        Set<Identifier> seen = new HashSet<>();
        var resources = manager.listResources("junk", id -> id.getPath().endsWith(".json"));
        for (var entry : resources.entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()) {
            try (var reader = entry.getValue().openAsReader()) {
                var json = JsonParser.parseReader(reader).getAsJsonObject();
                if (json.has("disabled") && json.get("disabled").getAsBoolean()) continue;
                if (!json.has("item") || !json.get("item").isJsonPrimitive() || !json.get("item").getAsJsonPrimitive().isString()
                        || !json.has("rarity") || !json.get("rarity").isJsonPrimitive() || !json.get("rarity").getAsJsonPrimitive().isString()) {
                    throw new IllegalArgumentException("expected string item and rarity");
                }
                String name = json.get("item").getAsString();
                Identifier itemId = Identifier.tryParse(name);
                if (itemId == null || !name.contains(":")) throw new IllegalArgumentException("invalid namespaced item ID: " + name);
                JunkRarity rarity = JunkRarity.valueOf(json.get("rarity").getAsString().toUpperCase(Locale.ROOT));
                if (!BuiltInRegistries.ITEM.containsKey(itemId)) {
                    LOGGER.warn("Skipping junk definition {}: item {} is not registered (optional mod may be absent)", entry.getKey(), itemId);
                    continue;
                }
                Item item = BuiltInRegistries.ITEM.getValue(itemId);
                if (item == Items.AIR) throw new IllegalArgumentException("air cannot be junk");
                if (!seen.add(itemId)) {
                    LOGGER.warn("Skipping duplicate junk item {} in {}", itemId, entry.getKey());
                    continue;
                }
                found.computeIfAbsent(rarity, ignored -> new ArrayList<>()).add(item);
            } catch (Exception exception) {
                LOGGER.warn("Invalid junk definition {}: {}", entry.getKey(), exception.toString());
            }
        }
        Map<JunkRarity, List<Item>> immutable = new EnumMap<>(JunkRarity.class);
        found.forEach((rarity, items) -> immutable.put(rarity, List.copyOf(items)));
        return Map.copyOf(immutable);
    }

    @Override protected void apply(Map<JunkRarity, List<Item>> prepared, ResourceManager manager, ProfilerFiller profiler) {
        pools = JunkOverrides.apply(prepared);
        LOGGER.info("Loaded {} junk definitions (common {}, uncommon {}, rare {}, epic {})", size(), count(JunkRarity.COMMON), count(JunkRarity.UNCOMMON), count(JunkRarity.RARE), count(JunkRarity.EPIC));
    }
    public static Map<JunkRarity, List<Item>> snapshot() { return pools; }
    public static int count(JunkRarity rarity) { return pools.getOrDefault(rarity, List.of()).size(); }
    public static int size() { return pools.values().stream().mapToInt(List::size).sum(); }
}
