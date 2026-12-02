package be.maarten.voidsalvage;

import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/** Checks the registered vanilla crafting recipes against their actual grids. */
public final class HookRecipeChecks {
    private static final Identifier NAME = Identifier.fromNamespaceAndPath(VoidSalvage.MODID, "hook_recipes");
    public static void register(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Identifier.fromNamespaceAndPath(VoidSalvage.MODID, "hook_recipe_test"));
        event.registerTest(NAME, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, NAME),
                new TestData<>(environment, Identifier.withDefaultNamespace("empty"), 20, 0, true)));
    }
    public static void check(GameTestHelper helper) {
        var iron = new ItemStack(Items.IRON_INGOT); var copper = new ItemStack(Items.COPPER_INGOT);
        var gold = new ItemStack(Items.GOLD_INGOT); var redstone = new ItemStack(Items.REDSTONE);
        var diamond = new ItemStack(Items.DIAMOND); var empty = ItemStack.EMPTY;
        assertRecipe(helper.getLevel(), "crude_hook", List.of(iron, empty, iron, empty, copper, empty, empty, new ItemStack(Items.STICK), empty), VoidSalvage.CRUDE_HOOK.get());
        assertRecipe(helper.getLevel(), "reinforced_hook", List.of(iron, gold, iron, redstone, new ItemStack(VoidSalvage.CRUDE_HOOK.get()), redstone, empty, iron, empty), VoidSalvage.REINFORCED_HOOK.get());
        assertRecipe(helper.getLevel(), "superior_hook", List.of(diamond, gold, diamond, redstone, new ItemStack(VoidSalvage.REINFORCED_HOOK.get()), redstone, empty, gold, empty), VoidSalvage.SUPERIOR_HOOK.get());
        helper.succeed();
    }
    private static void assertRecipe(ServerLevel level, String name, List<ItemStack> grid, Item expected) {
        var key = ResourceKey.<Recipe<?>>create(Registries.RECIPE, Identifier.fromNamespaceAndPath(VoidSalvage.MODID, name));
        var holder = level.recipeAccess().byKey(key).orElseThrow(() -> new AssertionError("Missing recipe " + name));
        if (!(holder.value() instanceof ShapedRecipe recipe)) throw new AssertionError("Recipe is not shaped: " + name);
        var input = CraftingInput.of(3, 3, grid);
        if (!recipe.matches(input, level) || !recipe.assemble(input).is(expected)) throw new AssertionError("Incorrect hook recipe " + name);
        if (!recipe.getRemainingItems(input).get(4).isEmpty()) throw new AssertionError("Upgrade hook was not consumed: " + name);
    }
    private HookRecipeChecks() {}
}
