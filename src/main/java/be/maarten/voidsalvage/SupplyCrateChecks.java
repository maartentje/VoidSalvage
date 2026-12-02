package be.maarten.voidsalvage;

import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/** Development checks for the built-in tables and both opening hands. */
public final class SupplyCrateChecks {
    private static final Identifier NAME = Identifier.fromNamespaceAndPath(VoidSalvage.MODID, "supply_crates");
    public static void register(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Identifier.fromNamespaceAndPath(VoidSalvage.MODID, "supply_crate_test"));
        event.registerTest(NAME, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, NAME),
                new TestData<>(environment, Identifier.withDefaultNamespace("empty"), 20, 0, true)));
    }
    public static void check(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        String[] names = {"forest", "desert", "jungle", "ocean", "frozen", "swamp", "farm", "nether", "end"};
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, player.position())
                .withParameter(LootContextParams.THIS_ENTITY, player).create(LootContextParamSets.CHEST);
        var display = CrateRewardsPayload.build(level.getServer().reloadableRegistries().lookup());
        int[] expectedCounts = {6, 6, 5, 6, 5, 7, 7, 9, 5};
        if (display.crates().size() != names.length) throw new AssertionError("Missing crate display entries");
        var slime = display.crates().get(5).details().get(Identifier.withDefaultNamespace("slime_ball"));
        if (!display.crates().get(5).rolls().equals("3–5") || slime == null || !slime.weight().equals("25") || !slime.quantity().equals("1–3"))
            throw new AssertionError("Incorrect crate JEI roll, weight, or quantity metadata: " + slime);
        var nether = display.crates().get(7).details();
        var blaze = nether.get(Identifier.withDefaultNamespace("blaze_powder"));
        var lava = nether.get(Identifier.withDefaultNamespace("lava_bucket"));
        if (blaze == null || !blaze.weight().equals("7") || !blaze.quantity().equals("1–2") || lava == null || !lava.weight().equals("1") || !lava.quantity().equals("1"))
            throw new AssertionError("Incorrect Nether Crate JEI rewards");
        String[] netherNames = {"netherrack", "soul_sand", "nether_wart", "quartz", "glowstone_dust", "crimson_fungus", "warped_fungus", "blaze_powder", "lava_bucket"};
        String[] netherWeights = {"20", "20", "15", "15", "12", "5", "5", "7", "1"};
        String[] netherCounts = {"3–6", "2–4", "1–3", "2–4", "2–4", "1", "1", "1–2", "1"};
        for (int i = 0; i < netherNames.length; i++) {
            var detail = nether.get(Identifier.withDefaultNamespace(netherNames[i]));
            if (detail == null || !detail.weight().equals(netherWeights[i]) || !detail.quantity().equals(netherCounts[i]))
                throw new AssertionError("Incorrect Nether Crate reward metadata for " + netherNames[i]);
        }
        for (int i = 0; i < names.length; i++) {
            if (display.crates().get(i).items().size() != expectedCounts[i]) throw new AssertionError("Incorrect JEI rewards for " + names[i] + ": " + display.crates().get(i).items());
            var key = ResourceKey.<LootTable>create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(VoidSalvage.MODID, "crates/" + names[i]));
            var table = level.getServer().reloadableRegistries().lookup().lookupOrThrow(Registries.LOOT_TABLE).get(key)
                    .orElseThrow(() -> new AssertionError("Missing crate table: " + key));
            for (int roll = 0; roll < 20; roll++) {
                var drops = table.value().getRandomItems(params);
                if (drops.size() < 3 || drops.size() > 5 || drops.stream().anyMatch(ItemStack::isEmpty)) throw new AssertionError("Invalid loot in " + names[i]);
                if (names[i].equals("end") && drops.stream().anyMatch(s -> s.is(Items.ENDER_EYE) || s.is(Items.ELYTRA) || s.is(Items.SHULKER_SHELL) || s.is(Items.DRAGON_BREATH))) throw new AssertionError("Forbidden end loot");
            }
            for (InteractionHand hand : InteractionHand.values()) {
                player.getInventory().clearContent();
                var crate = VoidSalvage.SUPPLY_CRATES.get(i).get();
                player.setItemInHand(hand, new ItemStack(crate, 3));
                if (crate.use(level, player, hand) != InteractionResult.SUCCESS || player.getItemInHand(hand).getCount() != 2)
                    throw new AssertionError("Opening failed for " + names[i] + " using " + hand);
                boolean gotLoot = false;
                for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                    var stack = player.getInventory().getItem(slot);
                    if (!stack.isEmpty() && !stack.is(crate)) gotLoot = true;
                }
                if (!gotLoot) throw new AssertionError("No loot inserted for " + names[i]);
            }
        }
        helper.succeed();
    }
    private SupplyCrateChecks() {}
}
