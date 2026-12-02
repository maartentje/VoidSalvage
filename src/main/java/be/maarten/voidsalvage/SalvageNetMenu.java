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

public class SalvageNetMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public SalvageNetMenu(int id, Inventory player) { this(id, player, new SimpleContainer(27), new SimpleContainerData(12)); }
    public SalvageNetMenu(int id, Inventory player, Container container, ContainerData data) {
        super(VoidSalvage.SALVAGE_NET_MENU.get(), id);
        checkContainerSize(container, 27);
        checkContainerDataCount(data, 12);
        this.container = container;
        this.data = data;
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) {
            addSlot(new Slot(container, col + row * 9, 8 + col * 18, 78 + row * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        }
        addStandardInventorySlots(player, 8, 154);
        addDataSlots(data);
    }
    public int value(int index) { return data.get(index); }
    public int salvageY() { return (value(3) << 16) | (value(2) & 0xffff); }
    @Override public boolean stillValid(Player player) { return container.stillValid(player); }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (index >= 27 || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (!moveItemStackTo(stack, 27, slots.size(), true)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
