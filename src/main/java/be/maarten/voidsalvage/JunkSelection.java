package be.maarten.voidsalvage;

import java.util.List;
import java.util.Map;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

/** Reusable server-side loot selection; does not depend on players or entities. */
public final class JunkSelection {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static boolean warnedInvalidHeights;
    public record Distribution(double depth, double[] probabilities, int[] counts) {}
    private JunkSelection() {}

    public static Distribution distribution(double y, Map<JunkRarity, List<Item>> pools) {
        double depth = LootMath.depth(y, VoidSalvageConfig.SHALLOW_Y.get(), VoidSalvageConfig.DEEP_Y.get());
        if (Double.isNaN(depth)) {
            if (!warnedInvalidHeights) LOGGER.warn("Invalid salvage depth configuration: shallowY must exceed deepY; junk selection is disabled.");
            warnedInvalidHeights = true;
        } else {
            warnedInvalidHeights = false;
        }
        boolean[] available = new boolean[4];
        int[] counts = new int[4];
        for (JunkRarity rarity : JunkRarity.values()) {
            counts[rarity.ordinal()] = pools.getOrDefault(rarity, List.of()).size();
            available[rarity.ordinal()] = counts[rarity.ordinal()] > 0;
        }
        return new Distribution(depth, LootMath.probabilities(depth, VoidSalvageConfig.SHALLOW_WEIGHTS.values(), VoidSalvageConfig.DEEP_WEIGHTS.values(), available), counts);
    }

    public static ItemStack choose(double y, RandomSource random) {
        Map<JunkRarity, List<Item>> pools = JunkPool.snapshot();
        double[] probabilities = distribution(y, pools).probabilities();
        int index = LootMath.selectRarity(probabilities, random.nextDouble());
        if (index < 0) return ItemStack.EMPTY;
        List<Item> items = pools.get(JunkRarity.values()[index]);
        return new ItemStack(items.get(random.nextInt(items.size())));
    }
}
