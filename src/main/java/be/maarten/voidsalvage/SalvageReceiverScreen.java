package be.maarten.voidsalvage;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class SalvageReceiverScreen extends AbstractContainerScreen<SalvageReceiverMenu> {
    private static final Identifier CHEST = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
    public SalvageReceiverScreen(SalvageReceiverMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 242); inventoryLabelY = 146;
    }
    @Override protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("gui.voidsalvage.receiver.scan"), button -> {
            if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
        }).bounds(leftPos + 58, topPos + 59, 60, 18).tooltip(Tooltip.create(Component.translatable("gui.voidsalvage.receiver.scan_tooltip"))).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.voidsalvage.receiver.range_button"), button -> {
            if (menu.horizontalRange() <= 0) return;
            if (ReceiverRangeView.toggle(menu.receiverPos(), menu.horizontalRange())) onClose();
        }).bounds(leftPos + 149, topPos + 39, 18, 18).tooltip(Tooltip.create(Component.translatable("gui.voidsalvage.receiver.range_button_tooltip"))).build());
    }
    @Override public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractBackground(graphics, mouseX, mouseY, delta);
        int x = leftPos, y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xffc6c6c6);
        graphics.fill(x, y, x + imageWidth, y + 2, 0xffffffff);
        graphics.fill(x, y, x + 2, y + imageHeight, 0xffffffff);
        graphics.fill(x, y + imageHeight - 2, x + imageWidth, y + imageHeight, 0xff555555);
        graphics.fill(x + imageWidth - 2, y, x + imageWidth, y + imageHeight, 0xff555555);
        for (int col = 0; col < 9; col++) {
            for (int row = 0; row < 3; row++) {
                slot(graphics, x + 7 + col * 18, y + 81 + row * 18);
                slot(graphics, x + 7 + col * 18, y + 157 + row * 18);
            }
            slot(graphics, x + 7 + col * 18, y + 215);
        }
    }
    private void slot(GuiGraphicsExtractor graphics, int x, int y) { graphics.blit(RenderPipelines.GUI_TEXTURED, CHEST, x, y, 7, 17, 18, 18, 256, 256); }
    @Override protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractLabels(graphics, mouseX, mouseY);
        graphics.text(font, Component.translatable("gui.voidsalvage.receiver.connected", menu.connectedCount()), 8, 18, 0xff404040, false);
        graphics.text(font, Component.translatable("gui.voidsalvage.receiver.rate", String.format(java.util.Locale.ROOT, "%.1f", menu.rateTenths() / 10.0)), 8, 30, 0xff404040, false);
        graphics.text(font, Component.translatable("gui.voidsalvage.receiver.range", menu.horizontalRange()), 8, 42, 0xff404040, false);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        if (mouseX >= leftPos + 8 && mouseX < leftPos + 145 && mouseY >= topPos + 18 && mouseY < topPos + 28)
            graphics.setTooltipForNextFrame(Component.translatable("gui.voidsalvage.receiver.connected_tooltip", menu.connectedCount(), menu.loadedCount(), Math.max(0, menu.connectedCount() - menu.loadedCount())), mouseX, mouseY);
        else if (mouseX >= leftPos + 8 && mouseX < leftPos + 168 && mouseY >= topPos + 30 && mouseY < topPos + 40)
            graphics.setTooltipForNextFrame(Component.translatable("gui.voidsalvage.receiver.rate_tooltip"), mouseX, mouseY);
    }
}
