package be.maarten.voidsalvage;

import java.util.stream.IntStream;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public class SalvageReceiverBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int SIZE = 27;
    private static final int[] SLOTS = IntStream.range(0, SIZE).toArray();
    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final List<BlockPos> connections = new ArrayList<>();
    private int loadedCount, nextNet;
    private long nextScanTime;
    int connectionCount() { return connections.size(); }
    public SalvageReceiverBlockEntity(BlockPos pos, BlockState state) { super(VoidSalvage.SALVAGE_RECEIVER_ENTITY.get(), pos, state); }
    @Override public int getContainerSize() { return SIZE; }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> value) { items = value; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }
    @Override public int[] getSlotsForFace(Direction side) { return SLOTS.clone(); }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return true; }
    @Override protected Component getDefaultName() { return Component.translatable("container.voidsalvage.salvage_receiver"); }
    @Override protected AbstractContainerMenu createMenu(int id, Inventory player) { return new SalvageReceiverMenu(id, player, this, data); }
    private boolean inRange(BlockPos pos) {
        long dx = (long) pos.getX() - worldPosition.getX(), dz = (long) pos.getZ() - worldPosition.getZ();
        int range = VoidSalvageConfig.RECEIVER_HORIZONTAL_RANGE.get();
        return dx * dx + dz * dz <= (long) range * range;
    }
    private @Nullable SalvageNetBlockEntity loadedNet(ServerLevel server, BlockPos pos) {
        var chunk = server.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) return null;
        var entity = chunk.getBlockEntity(pos);
        if (entity instanceof SalvageNetBlockEntity net && !net.isRemoved() && net.getBlockState().is(VoidSalvage.SALVAGE_NET.get())
                && net.getBlockState().getValue(SalvageNetBlock.HALF) == DoubleBlockHalf.UPPER) return net;
        return null;
    }
    public int scan(ServerLevel server) {
        if (server.getGameTime() < nextScanTime) return -1;
        nextScanTime = server.getGameTime() + 40;
        int range = VoidSalvageConfig.RECEIVER_HORIZONTAL_RANGE.get();
        List<BlockPos> found = new ArrayList<>();
        for (int x = (worldPosition.getX() - range) >> 4; x <= (worldPosition.getX() + range) >> 4; x++)
            for (int z = (worldPosition.getZ() - range) >> 4; z <= (worldPosition.getZ() + range) >> 4; z++) {
                var chunk = server.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (var pos : chunk.getBlockEntitiesPos()) {
                    var block = chunk.getBlockState(pos);
                    if (inRange(pos) && block.is(VoidSalvage.SALVAGE_NET.get()) && block.getValue(SalvageNetBlock.HALF) == DoubleBlockHalf.UPPER
                            && chunk.getBlockEntity(pos) instanceof SalvageNetBlockEntity net && !net.isRemoved())
                        found.add(pos.immutable());
                }
            }
        found.sort(java.util.Comparator.comparingInt((BlockPos p) -> p.getX()).thenComparingInt(p -> p.getZ()).thenComparingInt(p -> p.getY()));
        connections.clear(); connections.addAll(found); loadedCount = found.size(); nextNet = 0; setChanged();
        return found.size();
    }
    public static void tick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state, SalvageReceiverBlockEntity receiver) {
        if (level instanceof ServerLevel server && Math.floorMod(server.getGameTime() + pos.asLong(), 20) == 0) receiver.cycle(server);
    }
    void cycle(ServerLevel server) {
        int loaded = 0;
        boolean removed = false;
        for (var iterator = connections.iterator(); iterator.hasNext();) {
            BlockPos pos = iterator.next();
            if (!inRange(pos)) { iterator.remove(); removed = true; continue; }
            var chunk = server.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk == null) continue;
            if (loadedNet(server, pos) == null) { iterator.remove(); removed = true; }
            else loaded++;
        }
        loadedCount = loaded;
        if (removed) setChanged();
        if (connections.isEmpty()) { nextNet = 0; return; }
        nextNet = Math.floorMod(nextNet, connections.size());
        if (!hasCapacity()) return;
        for (int i = 0; i < connections.size(); i++) {
            int index = (nextNet + i) % connections.size();
            var net = loadedNet(server, connections.get(index));
            if (net != null && transferOneStack(net)) { nextNet = (index + 1) % connections.size(); return; }
        }
        nextNet = (nextNet + 1) % connections.size();
    }
    private boolean hasCapacity() {
        for (ItemStack stack : items) if (stack.isEmpty() || stack.getCount() < getMaxStackSize(stack)) return true;
        return false;
    }
    private boolean transferOneStack(SalvageNetBlockEntity net) {
        for (int slot = 0; slot < net.getContainerSize(); slot++) {
            ItemStack source = net.getItem(slot);
            if (source.isEmpty()) continue;
            ItemStack remainder = source.copy();
            for (ItemStack target : items) if (!target.isEmpty() && ItemStack.isSameItemSameComponents(target, remainder)) {
                int amount = Math.min(remainder.getCount(), Math.max(0, getMaxStackSize(target) - target.getCount()));
                target.grow(amount); remainder.shrink(amount);
                if (remainder.isEmpty()) break;
            }
            for (int i = 0; i < SIZE && !remainder.isEmpty(); i++) if (items.get(i).isEmpty())
                items.set(i, remainder.split(Math.min(remainder.getCount(), getMaxStackSize(remainder))));
            int moved = source.getCount() - remainder.getCount();
            if (moved > 0) { net.removeItem(slot, moved); setChanged(); return true; }
        }
        return false;
    }
    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) { return switch (index) {
            case 0 -> VoidSalvageConfig.RECEIVER_HORIZONTAL_RANGE.get();
            case 1 -> connections.size() & 0xffff;
            case 2 -> loadedCount & 0xffff;
            case 3 -> rateTenths() & 0xffff;
            case 4 -> rateTenths() >>> 16;
            case 5 -> worldPosition.getX() & 0xffff;
            case 6 -> worldPosition.getX() >> 16;
            case 7 -> worldPosition.getY() & 0xffff;
            case 8 -> worldPosition.getY() >> 16;
            case 9 -> worldPosition.getZ() & 0xffff;
            case 10 -> worldPosition.getZ() >> 16;
            case 11 -> connections.size() >>> 16;
            case 12 -> loadedCount >>> 16;
            default -> 0;
        }; }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return 13; }
    };
    private int rateTenths() { return (int) Math.min(Integer.MAX_VALUE, Math.round(loadedCount * NetCatchMath.averagePerMinute(VoidSalvageConfig.NET_MIN_INTERVAL.get(), VoidSalvageConfig.netMaxInterval()) * 10)); }
    @Override protected void saveAdditional(ValueOutput out) { super.saveAdditional(out); ContainerHelper.saveAllItems(out, items); out.store("Connections", BlockPos.CODEC.listOf(), connections); }
    @Override protected void loadAdditional(ValueInput in) { super.loadAdditional(in); items = NonNullList.withSize(SIZE, ItemStack.EMPTY); ContainerHelper.loadAllItems(in, items); connections.clear(); connections.addAll(new LinkedHashSet<>(in.read("Connections", BlockPos.CODEC.listOf()).orElse(List.of()))); loadedCount = 0; nextNet = 0; }
}
