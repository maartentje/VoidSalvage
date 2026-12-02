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
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;

public class SalvageReceiverMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;
    public SalvageReceiverMenu(int id, Inventory player) { this(id, player, new SimpleContainer(SalvageReceiverBlockEntity.SIZE), new SimpleContainerData(13)); }
    public SalvageReceiverMenu(int id, Inventory player, Container container, ContainerData data) {
        super(VoidSalvage.SALVAGE_RECEIVER_MENU.get(), id);
        checkContainerSize(container, SalvageReceiverBlockEntity.SIZE); checkContainerDataCount(data, 13);
        this.container = container; this.data = data;
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(container, col + row * 9, 8 + col * 18, 82 + row * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        addStandardInventorySlots(player, 8, 158);
        addDataSlots(data);
    }
    public int horizontalRange() { return data.get(0); }
    public int connectedCount() { return (data.get(11) << 16) | (data.get(1) & 0xffff); }
    public int loadedCount() { return (data.get(12) << 16) | (data.get(2) & 0xffff); }
    public int rateTenths() { return (data.get(4) << 16) | (data.get(3) & 0xffff); }
    public BlockPos receiverPos() { return new BlockPos((data.get(6) << 16) | (data.get(5) & 0xffff), (data.get(8) << 16) | (data.get(7) & 0xffff), (data.get(10) << 16) | (data.get(9) & 0xffff)); }
    @Override public boolean clickMenuButton(Player player, int id) {
        if (id != 0 || !(player instanceof ServerPlayer serverPlayer) || !(container instanceof SalvageReceiverBlockEntity receiver)
                || player.containerMenu != this || !stillValid(player) || !(player.level() instanceof ServerLevel server)) return false;
        int found = receiver.scan(server);
        if (found < 0) serverPlayer.sendOverlayMessage(Component.translatable("gui.voidsalvage.receiver.cooldown"));
        else serverPlayer.sendOverlayMessage(Component.translatable(found == 0 ? "gui.voidsalvage.receiver.scan_empty" : "gui.voidsalvage.receiver.scan_found", found));
        return true;
    }
    @Override public boolean stillValid(Player player) { return container.stillValid(player); }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (index >= SalvageReceiverBlockEntity.SIZE || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), original = stack.copy();
        if (!moveItemStackTo(stack, SalvageReceiverBlockEntity.SIZE, slots.size(), true)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
