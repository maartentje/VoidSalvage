package be.maarten.voidsalvage;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;

/** Applies the optional server-local file after datapack definitions, without modifying it. */
public final class JunkOverrides {
    private static final Logger LOGGER = LogUtils.getLogger();
    private JunkOverrides() {}

    public static Path path() { return FMLPaths.CONFIGDIR.get().resolve("voidsalvage").resolve("junk_overrides.json"); }

    public static Map<JunkRarity, List<Item>> apply(Map<JunkRarity, List<Item>> base) {
        Path path = path();
        if (!Files.exists(path)) return base;
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            var overrides = root.has("overrides") ? root.getAsJsonArray("overrides") : null;
            var disabled = root.has("disabledItems") ? root.getAsJsonArray("disabledItems") : null;
            Map<Item, JunkRarity> changes = new java.util.LinkedHashMap<>();
            Set<Item> removed = new HashSet<>();
            Set<Identifier> seen = new HashSet<>();
            if (overrides != null) for (var entry : overrides) {
                try {
                    JsonObject object = entry.getAsJsonObject();
                    Identifier id = parseId(object.get("item").getAsString());
                    JunkRarity rarity = JunkRarity.valueOf(object.get("rarity").getAsString().toUpperCase(Locale.ROOT));
                    if (!seen.add(id)) { LOGGER.warn("Duplicate junk override for {}; ignoring later entry", id); continue; }
                    Item item = resolve(id);
                    if (item != null) changes.put(item, rarity);
                } catch (Exception ex) { LOGGER.warn("Invalid junk override entry {}: {}", entry, ex.toString()); }
            }
            if (disabled != null) for (var entry : disabled) {
                try {
                    Identifier id = parseId(entry.getAsString());
                    if (!seen.add(id)) { LOGGER.warn("Duplicate or conflicting junk override for {}; ignoring later entry", id); continue; }
                    Item item = resolve(id);
                    if (item != null) removed.add(item);
                } catch (Exception ex) { LOGGER.warn("Invalid disabled junk entry {}: {}", entry, ex.toString()); }
            }
            Map<JunkRarity, List<Item>> result = new EnumMap<>(JunkRarity.class);
            for (JunkRarity rarity : JunkRarity.values()) {
                List<Item> items = new ArrayList<>();
                for (Item item : base.getOrDefault(rarity, List.of())) {
                    if (!removed.contains(item) && !changes.containsKey(item)) items.add(item);
                }
                changes.forEach((item, target) -> { if (target == rarity) items.add(item); });
                if (!items.isEmpty()) result.put(rarity, List.copyOf(items));
            }
            if (result.isEmpty()) LOGGER.warn("Junk overrides leave the effective junk pool empty; collection is disabled");
            return Map.copyOf(result);
        } catch (Exception ex) {
            LOGGER.error("Cannot read junk overrides at {}; using datapack definitions unchanged: {}", path, ex.toString());
            return base;
        }
    }

    private static Identifier parseId(String text) {
        Identifier id = Identifier.tryParse(text);
        if (id == null || !text.contains(":")) throw new IllegalArgumentException("invalid namespaced item ID: " + text);
        return id;
    }

    private static Item resolve(Identifier id) {
        if (!BuiltInRegistries.ITEM.containsKey(id)) {
            LOGGER.warn("Junk override item {} is not registered; retaining its file entry", id);
            return null;
        }
        Item item = BuiltInRegistries.ITEM.getValue(id);
        if (item == Items.AIR) throw new IllegalArgumentException("air cannot be junk");
        return item;
    }
}
