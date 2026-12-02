package be.maarten.voidsalvage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class SalvageReceiverChecks {
    private static final Identifier NAME = Identifier.fromNamespaceAndPath(VoidSalvage.MODID, "salvage_receiver");
    public static void register(RegisterGameTestsEvent event) {
        var env = event.registerEnvironment(Identifier.fromNamespaceAndPath(VoidSalvage.MODID, "receiver_test"));
        event.registerTest(NAME, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, NAME),
                new TestData<>(env, Identifier.withDefaultNamespace("empty"), 20, 0, true)));
    }
    public static void check(GameTestHelper helper) {
        var pos = BlockPos.ZERO;
        helper.setBlock(pos, VoidSalvage.SALVAGE_RECEIVER.get());
        var receiver = helper.getBlockEntity(pos, SalvageReceiverBlockEntity.class);
        var iron = ItemResource.of(Items.IRON_INGOT);
        for (int i = 0; i < SalvageReceiverBlockEntity.SIZE; i++) receiver.setItem(i, new ItemStack(Items.IRON_INGOT, 2));
        Direction[] sides = {null, Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
        for (Direction side : sides) {
            var handler = helper.getLevel().getCapability(Capabilities.Item.BLOCK, helper.absolutePos(pos), side);
            if (handler == null || handler.size() != SalvageReceiverBlockEntity.SIZE) throw new AssertionError("Missing Receiver capability " + side);
            try (var tx = Transaction.openRoot()) {
                for (int i = 0; i < SalvageReceiverBlockEntity.SIZE; i++) {
                    if (handler.insert(i, iron, 1, tx) != 0 || handler.extract(i, iron, 1, tx) != 1)
                        throw new AssertionError("Incorrect Receiver capability at " + side + ":" + i);
                    if (side != null && (receiver.canPlaceItemThroughFace(i, iron.toStack(), side) || !receiver.canTakeItemThroughFace(i, iron.toStack(), side)))
                        throw new AssertionError("Incorrect Receiver hopper access at " + side + ":" + i);
                }
            }
        }
        receiver.clearContent();
        BlockPos first = new BlockPos(3, 5, 0), second = new BlockPos(4, 70, 0), outside = new BlockPos(17, 5, 0);
        for (BlockPos netPos : new BlockPos[]{first, second, outside}) {
            helper.setBlock(netPos.below(), VoidSalvage.SALVAGE_NET.get().defaultBlockState().setValue(SalvageNetBlock.HALF, DoubleBlockHalf.LOWER));
            helper.setBlock(netPos, VoidSalvage.SALVAGE_NET.get().defaultBlockState().setValue(SalvageNetBlock.HALF, DoubleBlockHalf.UPPER));
        }
        int found = receiver.scan(helper.getLevel());
        if (found != 2) throw new AssertionError("Expected two in-range nets at different heights, got " + found);
        var saved = receiver.saveWithFullMetadata(helper.getLevel().registryAccess());
        var restored = BlockEntity.loadStatic(receiver.getBlockPos(), receiver.getBlockState(), saved, helper.getLevel().registryAccess());
        if (!(restored instanceof SalvageReceiverBlockEntity copy) || copy.connectionCount() != 2)
            throw new AssertionError("Receiver connections did not persist");
        var firstNet = helper.getBlockEntity(first, SalvageNetBlockEntity.class);
        var secondNet = helper.getBlockEntity(second, SalvageNetBlockEntity.class);
        firstNet.setItem(0, new ItemStack(Items.IRON_INGOT, 10));
        secondNet.setItem(0, new ItemStack(Items.GOLD_INGOT, 3));
        receiver.setItem(0, new ItemStack(Items.IRON_INGOT, 60));
        for (int i = 1; i < SalvageReceiverBlockEntity.SIZE; i++) receiver.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
        receiver.cycle(helper.getLevel());
        if (receiver.getItem(0).getCount() != 64 || firstNet.getItem(0).getCount() != 6 || secondNet.getItem(0).getCount() != 3)
            throw new AssertionError("Partial transfer or full Receiver handling failed");
        receiver.setItem(1, ItemStack.EMPTY);
        receiver.cycle(helper.getLevel());
        if (!receiver.getItem(1).is(Items.GOLD_INGOT) || receiver.getItem(1).getCount() != 3 || !secondNet.getItem(0).isEmpty())
            throw new AssertionError("Round-robin transfer did not resume");
        BlockPos secondReceiverPos = new BlockPos(1, 0, 1);
        helper.setBlock(secondReceiverPos, VoidSalvage.SALVAGE_RECEIVER.get());
        var secondReceiver = helper.getBlockEntity(secondReceiverPos, SalvageReceiverBlockEntity.class);
        secondReceiver.scan(helper.getLevel());
        secondReceiver.cycle(helper.getLevel());
        receiver.cycle(helper.getLevel());
        if (!firstNet.getItem(0).isEmpty() || secondReceiver.getItem(0).getCount() != 6 || receiver.getItem(0).getCount() != 64)
            throw new AssertionError("Shared net transfer duplicated or lost items");
        helper.setBlock(first, net.minecraft.world.level.block.Blocks.AIR);
        receiver.cycle(helper.getLevel());
        if (receiver.connectionCount() != 1) throw new AssertionError("Removed net connection was not pruned");
        helper.succeed();
    }
    private SalvageReceiverChecks() {}
}
