package be.maarten.voidsalvage;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public class SalvageNetBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public enum Status { ACTIVE, OBSTRUCTED, FULL, INVALID }
    private static final int[] SLOTS = IntStream.range(0, 27).toArray();
    private NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
    private ItemStack pending = ItemStack.EMPTY;
    private int selectedInterval;
    private int remaining;
    private int clearance;
    private int required;
    private Status status = Status.INVALID;
    private double[] probabilities = new double[4];
    private Map<JunkRarity, List<Item>> cachedPool;
    private double[] cachedShallow;
    private double[] cachedDeep;
    private int cachedShallowY;
    private int cachedDeepY;

    public SalvageNetBlockEntity(BlockPos pos, BlockState state) { super(VoidSalvage.SALVAGE_NET_ENTITY.get(), pos, state); }
    @Override public int getContainerSize() { return 27; }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> value) { items = value; }
    @Override protected Component getDefaultName() { return Component.translatable("container.voidsalvage.salvage_net"); }
    @Override protected AbstractContainerMenu createMenu(int id, Inventory inventory) { return new SalvageNetMenu(id, inventory, this, data); }
    @Override public int[] getSlotsForFace(Direction side) { return SLOTS.clone(); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return true; }
    public Status operatingStatus() { return status; }
    public double collectionRatePerMinute() { return NetCatchMath.averagePerMinute(VoidSalvageConfig.NET_MIN_INTERVAL.get(), VoidSalvageConfig.netMaxInterval()); }
    public double[] rarityProbabilities() { return probabilities.clone(); }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("CatchInterval", selectedInterval);
        out.putInt("CatchRemaining", remaining);
        if (!pending.isEmpty()) out.store("Pending", ItemStack.CODEC, pending);
    }
    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items = NonNullList.withSize(27, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(in, items);
        selectedInterval = Math.max(0, in.getIntOr("CatchInterval", 0));
        remaining = Math.clamp(in.getIntOr("CatchRemaining", selectedInterval), 0, selectedInterval);
        pending = in.read("Pending", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }
    @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && !pending.isEmpty()) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), pending);
    }
    private boolean hasRoom(ItemStack stack) {
        for (ItemStack existing : items) {
            if (existing.isEmpty()) return true;
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(existing, stack) && existing.getCount() < getMaxStackSize(existing)) return true;
            if (stack.isEmpty() && existing.getCount() < getMaxStackSize(existing)) return true;
        }
        return false;
    }
    private boolean insertPending() {
        if (pending.isEmpty()) return true;
        for (int i = 0; i < items.size(); i++) {
            ItemStack existing = items.get(i);
            if (existing.isEmpty()) { items.set(i, pending.copy()); pending = ItemStack.EMPTY; setChanged(); return true; }
            if (ItemStack.isSameItemSameComponents(existing, pending) && existing.getCount() < getMaxStackSize(existing)) {
                existing.grow(1); pending.shrink(1); setChanged();
                if (pending.isEmpty()) return true;
            }
        }
        return false;
    }
    private void refresh(ServerLevel level) {
        required = VoidSalvageConfig.NET_CLEARANCE.get();
        clearance = SalvageNetClearance.count(level, worldPosition, required);
        var pools = JunkPool.snapshot();
        double[] shallow = VoidSalvageConfig.SHALLOW_WEIGHTS.values();
        double[] deep = VoidSalvageConfig.DEEP_WEIGHTS.values();
        int shallowY = VoidSalvageConfig.SHALLOW_Y.get();
        int deepY = VoidSalvageConfig.DEEP_Y.get();
        if (pools != cachedPool || !Arrays.equals(shallow, cachedShallow) || !Arrays.equals(deep, cachedDeep)
                || shallowY != cachedShallowY || deepY != cachedDeepY) {
            probabilities = JunkSelection.distribution(worldPosition.getY(), pools).probabilities();
            cachedPool = pools;
            cachedShallow = shallow;
            cachedDeep = deep;
            cachedShallowY = shallowY;
            cachedDeepY = deepY;
        }
        BlockState lower = level.getBlockState(worldPosition.below());
        boolean validStructure = lower.is(VoidSalvage.SALVAGE_NET.get()) && lower.getValue(SalvageNetBlock.HALF) == DoubleBlockHalf.LOWER;
        if (!validStructure || !VoidSalvageLocations.isDimensionAllowed(level) || Arrays.stream(probabilities).sum() <= 0) status = Status.INVALID;
        else if (clearance < required) status = Status.OBSTRUCTED;
        else if (!hasRoom(pending)) status = Status.FULL;
        else status = Status.ACTIVE;
    }
    public static void tick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state, SalvageNetBlockEntity net) {
        if (!(level instanceof ServerLevel server)) return;
        net.refresh(server);
        if (net.status != Status.ACTIVE) return;
        if (!net.pending.isEmpty()) {
            if (!net.insertPending()) { net.status = Status.FULL; return; }
            net.startCycle(server);
            return;
        }
        if (net.selectedInterval == 0) net.startCycle(server);
        if (net.remaining > 0) net.remaining--;
        server.blockEntityChanged(pos);
        if (net.remaining > 0) return;
        net.pending = JunkSelection.choose(pos.getY(), server.getRandom());
        if (net.pending.isEmpty()) { net.status = Status.INVALID; return; }
        if (net.insertPending()) net.startCycle(server);
        net.setChanged();
        if (!net.pending.isEmpty() || !net.hasRoom(ItemStack.EMPTY)) net.status = Status.FULL;
    }

    private void startCycle(ServerLevel server) {
        selectedInterval = NetCatchMath.interval(VoidSalvageConfig.NET_MIN_INTERVAL.get(), VoidSalvageConfig.netMaxInterval(), server.getRandom().nextDouble());
        remaining = selectedInterval;
        server.blockEntityChanged(worldPosition);
    }

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> status.ordinal();
                case 1 -> 0;
                case 2 -> worldPosition.getY() & 0xffff;
                case 3 -> worldPosition.getY() >> 16;
                case 4 -> clearance;
                case 5 -> required;
                case 6 -> 0;
                case 7, 8, 9, 10 -> (int) Math.round(probabilities[index - 7] * 10000);
                case 11 -> 0;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) {}
        @Override public int getCount() { return 12; }
    };
}
