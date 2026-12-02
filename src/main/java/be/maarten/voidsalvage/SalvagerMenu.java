package be.maarten.voidsalvage;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class SalvagerMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;
    public SalvagerMenu(int id, Inventory player) { this(id, player, new SimpleContainer(SalvagerBlockEntity.SIZE), new SimpleContainerData(1)); }
    public SalvagerMenu(int id, Inventory player, Container container, ContainerData data) {
        super(VoidSalvage.SALVAGER_MENU.get(), id);
        checkContainerSize(container, SalvagerBlockEntity.SIZE);
        this.container = container;
        checkContainerDataCount(data, 1);
        this.data = data;
        for (int col = 0; col < 9; col++) addSlot(new Slot(container, col, 8 + col * 18, 30) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(getContainerSlot(), stack); }
        });
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(container, 9 + row * 9 + col, 8 + col * 18, 88 + row * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        addStandardInventorySlots(player, 8, 160);
        addDataSlots(data);
    }
    public int progress() { return data.get(0); }
    @Override public boolean stillValid(Player player) { return container.stillValid(player); }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), original = stack.copy();
        if (index < SalvagerBlockEntity.SIZE) {
            if (!moveItemStackTo(stack, SalvagerBlockEntity.SIZE, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!container.canPlaceItem(0, stack) || !moveItemStackTo(stack, 0, SalvagerBlockEntity.INPUT_SIZE, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
