package be.maarten.voidsalvage;

import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** Development GameTest for both hopper and capability access paths. */
public final class SalvagerAutomationChecks {
    private static final Identifier NAME = Identifier.fromNamespaceAndPath(VoidSalvage.MODID, "salvager_automation");
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, VoidSalvage.MODID);
    static {
        FUNCTIONS.register("salvager_automation", () -> SalvagerAutomationChecks::check);
        FUNCTIONS.register("supply_crates", () -> SupplyCrateChecks::check);
        FUNCTIONS.register("hook_recipes", () -> HookRecipeChecks::check);
        FUNCTIONS.register("salvage_receiver", () -> SalvageReceiverChecks::check);
    }
    public static void register(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Identifier.fromNamespaceAndPath(VoidSalvage.MODID, "salvager_test"));
        var data = new TestData<>(environment, Identifier.withDefaultNamespace("empty"), 20, 0, true);
        event.registerTest(NAME, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, NAME), data));
    }
    private static void check(GameTestHelper helper) {
        BlockPos pos = BlockPos.ZERO;
        helper.setBlock(pos, VoidSalvage.SALVAGER.get());
        var entity = helper.getBlockEntity(pos, SalvagerBlockEntity.class);
        var valid = ItemResource.of(VoidSalvage.INDUSTRIAL_SCRAP.getFirst().get());
        var invalid = ItemResource.of(Items.STONE);
        var output = ItemResource.of(Items.IRON_INGOT);
        for (int i = 0; i < SalvagerBlockEntity.INPUT_SIZE; i++) entity.setItem(i, valid.toStack(2));
        for (int i = SalvagerBlockEntity.INPUT_SIZE; i < SalvagerBlockEntity.SIZE; i++) entity.setItem(i, output.toStack(2));
        Direction[] sides = {null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
        for (Direction side : sides) {
            var handler = helper.getLevel().getCapability(Capabilities.Item.BLOCK, helper.absolutePos(pos), side);
            if (handler == null || handler.size() != SalvagerBlockEntity.SIZE) throw new AssertionError("Missing capability on " + side);
            try (var transaction = Transaction.openRoot()) {
                for (int i = 0; i < SalvagerBlockEntity.SIZE; i++) {
                    boolean input = i < SalvagerBlockEntity.INPUT_SIZE;
                    if (input) {
                        if (handler.extract(i, valid, 1, transaction) != 0 || handler.insert(i, invalid, 1, transaction) != 0 || handler.insert(i, valid, 1, transaction) != 1)
                            throw new AssertionError("Invalid input capability behavior at " + side + ":" + i);
                    } else if (handler.insert(i, valid, 1, transaction) != 0 || handler.extract(i, output, 1, transaction) != 1)
                        throw new AssertionError("Invalid output capability behavior at " + side + ":" + i);
                    if (side != null && (entity.canTakeItemThroughFace(i, input ? valid.toStack() : output.toStack(), side) == input || entity.canPlaceItemThroughFace(i, valid.toStack(), side) != input))
                        throw new AssertionError("Invalid hopper access at " + side + ":" + i);
                }
            }
        }
        helper.succeed();
    }
    private SalvagerAutomationChecks() {}
}
