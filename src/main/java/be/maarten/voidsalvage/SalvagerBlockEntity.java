package be.maarten.voidsalvage;

import java.util.ArrayList;
import java.util.List;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;

public class SalvagerBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int INPUT_SIZE = 9, OUTPUT_SIZE = 27, SIZE = INPUT_SIZE + OUTPUT_SIZE;
    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private int activeSlot = -1, progress;
    private @Nullable ResourceKey<Recipe<?>> activeKey;
    private @Nullable SalvagerRecipe activeRecipe;
    private ItemStack activeInput = ItemStack.EMPTY;
    private @Nullable RecipeMap recipeMap;
    private boolean activeRecipeValid = true;
    private boolean inventoryDirty = true;
    private @Nullable List<ItemStack> plannedOutput;
    // Null means not rolled; an empty list is a completed roll with no successes.
    private @Nullable List<ItemStack> pendingOutputs;
    private static final int[] AUTOMATION_SLOTS = java.util.stream.IntStream.range(0, SIZE).toArray();
    private @Nullable ResourceHandler<ItemResource> automation;

    public SalvagerBlockEntity(BlockPos pos, BlockState state) { super(VoidSalvage.SALVAGER_ENTITY.get(), pos, state); }
    @Override public int getContainerSize() { return SIZE; }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> value) { items = value; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot >= 0 && slot < INPUT_SIZE && findRecipe(stack) != null; }
    @Override public int[] getSlotsForFace(Direction side) { return AUTOMATION_SLOTS.clone(); }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot >= INPUT_SIZE && slot < SIZE; }

    public ResourceHandler<ItemResource> automation() {
        if (automation == null) {
            ResourceHandler<ItemResource> delegate = VanillaContainerWrapper.of(this);
            automation = new ResourceHandler<>() {
                @Override public int size() { return delegate.size(); }
                @Override public ItemResource getResource(int index) { return delegate.getResource(index); }
                @Override public long getAmountAsLong(int index) { return delegate.getAmountAsLong(index); }
                @Override public long getCapacityAsLong(int index, ItemResource resource) {
                    return !resource.isEmpty() && !isValid(index, resource) ? 0 : delegate.getCapacityAsLong(index, resource);
                }
                @Override public boolean isValid(int index, ItemResource resource) { return index >= 0 && index < INPUT_SIZE && delegate.isValid(index, resource); }
                @Override public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
                    TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
                    return isValid(index, resource) ? delegate.insert(index, resource, amount, transaction) : 0;
                }
                @Override public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
                    TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
                    return index >= INPUT_SIZE && index < SIZE ? delegate.extract(index, resource, amount, transaction) : 0;
                }
            };
        }
        return automation;
    }
    @Override protected Component getDefaultName() { return Component.translatable("container.voidsalvage.salvager"); }
    @Override protected AbstractContainerMenu createMenu(int id, Inventory inventory) { return new SalvagerMenu(id, inventory, this, data); }
    @Override public void setChanged() { inventoryDirty = true; super.setChanged(); }

    private @Nullable RecipeHolder<SalvagerRecipe> findRecipe(ItemStack stack) {
        if (!(level instanceof ServerLevel server) || stack.isEmpty()) return null;
        return server.recipeAccess().getRecipeFor(VoidSalvage.SALVAGER_RECIPE_TYPE.get(), new SingleRecipeInput(stack), server).orElse(null);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, SalvagerBlockEntity entity) {
        if (level instanceof ServerLevel server) entity.process(server);
    }

    private void process(ServerLevel server) {
        RecipeMap currentMap = server.recipeAccess().recipeMap();
        if (recipeMap != currentMap) {
            recipeMap = currentMap;
            inventoryDirty = true;
            if (activeKey != null) {
                RecipeHolder<?> current = currentMap.byKey(activeKey);
                if (current == null || !(current.value() instanceof SalvagerRecipe recipe) || !sameRecipe(server, recipe, activeRecipe)) {
                    if (pendingOutputs == null) reset(); else activeRecipeValid = false;
                } else { activeRecipe = recipe; activeRecipeValid = true; }
            }
        }
        // Never discard a completed roll just because its recipe was reloaded.
        if (activeRecipe != null && !activeRecipeValid) return;
        if (activeRecipe != null && (activeSlot < 0 || activeSlot >= INPUT_SIZE ||
                !ItemStack.isSameItemSameComponents(activeInput, items.get(activeSlot)) ||
                !activeRecipe.matches(new SingleRecipeInput(items.get(activeSlot)), server))) {
            // A completed roll stays bound to its original input until it is restored.
            if (pendingOutputs != null) return;
            reset();
        }
        if (activeRecipe == null && inventoryDirty) {
            for (int i = 0; i < INPUT_SIZE; i++) {
                RecipeHolder<SalvagerRecipe> recipe = findRecipe(items.get(i));
                if (recipe != null) {
                    activeSlot = i;
                    activeKey = recipe.id();
                    activeRecipe = recipe.value();
                    activeInput = items.get(i).copyWithCount(1);
                    super.setChanged();
                    break;
                }
            }
        }
        if (activeRecipe == null) { inventoryDirty = false; return; }
        if (pendingOutputs == null) {
            progress++;
            if (progress < VoidSalvageConfig.SALVAGER_DURATION.get()) { super.setChanged(); return; }
            pendingOutputs = new ArrayList<>();
            for (var output : activeRecipe.outputs()) {
                if (server.getRandom().nextDouble() < output.chance()) pendingOutputs.add(output.stack().create());
            }
            inventoryDirty = true;
            super.setChanged();
        }
        if (inventoryDirty) { plannedOutput = planOutputs(pendingOutputs); inventoryDirty = false; }
        if (plannedOutput != null) {
            for (int i = 0; i < OUTPUT_SIZE; i++) items.set(INPUT_SIZE + i, plannedOutput.get(i));
            items.get(activeSlot).shrink(1);
            reset();
            inventoryDirty = true;
        }
        // Progress is persisted; menu synchronization sends only changed values to viewers.
        super.setChanged();
    }

    private static boolean sameRecipe(ServerLevel server, SalvagerRecipe current, @Nullable SalvagerRecipe saved) {
        if (saved == null) return false;
        // Custom ingredients need not implement structural equality; compare their serialized definitions.
        var ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var oldData = SalvagerRecipe.CODEC.codec().encodeStart(ops, saved).result();
        var newData = SalvagerRecipe.CODEC.codec().encodeStart(ops, current).result();
        if (oldData.isEmpty() || newData.isEmpty()) return false;
        // The legacy duration field is accepted but no longer affects an operation.
        oldData.get().getAsJsonObject().remove("duration");
        newData.get().getAsJsonObject().remove("duration");
        return oldData.equals(newData);
    }

    // Work entirely on copies, committing only after every result fits.
    private @Nullable List<ItemStack> planOutputs(List<ItemStack> outputs) {
        List<ItemStack> result = new ArrayList<>(OUTPUT_SIZE);
        for (int i = INPUT_SIZE; i < SIZE; i++) result.add(items.get(i).copy());
        for (var output : outputs) {
            ItemStack remaining = output.copy();
            if (remaining.isEmpty()) return null;
            for (ItemStack existing : result) {
                if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, remaining)) {
                    int amount = Math.min(remaining.getCount(), Math.max(0, getMaxStackSize(existing) - existing.getCount()));
                    existing.grow(amount);
                    remaining.shrink(amount);
                    if (remaining.isEmpty()) break;
                }
            }
            for (int i = 0; i < OUTPUT_SIZE && !remaining.isEmpty(); i++) {
                if (result.get(i).isEmpty()) result.set(i, remaining.split(Math.min(remaining.getCount(), getMaxStackSize(remaining))));
            }
            if (!remaining.isEmpty()) return null;
        }
        return result;
    }
    private void reset() {
        activeSlot = -1; activeKey = null; activeRecipe = null; activeInput = ItemStack.EMPTY; progress = 0; plannedOutput = null; pendingOutputs = null;
        activeRecipeValid = true;
        inventoryDirty = true;
        super.setChanged();
    }
    private final ContainerData data = new ContainerData() {
        // Synchronize only visible pixel changes, rather than a packet for every tick.
        @Override public int get(int index) { return index == 0 && activeRecipe != null ? (int) Math.min(21, 21L * progress / VoidSalvageConfig.SALVAGER_DURATION.get()) : 0; }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return 1; }
    };
    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        if (activeRecipe != null && activeKey != null && !activeInput.isEmpty()) {
            out.putInt("ActiveSlot", activeSlot);
            out.putInt("Progress", progress);
            out.store("ActiveRecipeId", Recipe.KEY_CODEC, activeKey);
            out.store("ActiveRecipe", SalvagerRecipe.CODEC.codec(), activeRecipe);
            out.store("ActiveInput", ItemStack.CODEC, activeInput);
            if (pendingOutputs != null) out.store("PendingOutputs", ItemStack.CODEC.listOf(), pendingOutputs);
        }
    }
    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(in, items);
        activeSlot = in.getIntOr("ActiveSlot", -1);
        progress = Math.max(0, in.getIntOr("Progress", 0));
        activeKey = in.read("ActiveRecipeId", Recipe.KEY_CODEC).orElse(null);
        activeRecipe = in.read("ActiveRecipe", SalvagerRecipe.CODEC.codec()).orElse(null);
        activeInput = in.read("ActiveInput", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        pendingOutputs = in.read("PendingOutputs", ItemStack.CODEC.listOf()).orElse(null);
        if (activeKey == null || activeRecipe == null || activeInput.isEmpty() || activeSlot < 0 || activeSlot >= INPUT_SIZE) {
            activeSlot = -1; activeKey = null; activeRecipe = null; activeInput = ItemStack.EMPTY; progress = 0;
            pendingOutputs = null;
        }
        recipeMap = null; activeRecipeValid = true; plannedOutput = null; inventoryDirty = true;
    }
}
