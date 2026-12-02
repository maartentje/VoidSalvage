package be.maarten.voidsalvage;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class SalvagerScreen extends AbstractContainerScreen<SalvagerMenu> {
    private static final Identifier CHEST = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
    public SalvagerScreen(SalvagerMenu menu, Inventory inventory, Component title) { super(menu, inventory, title, 176, 244); inventoryLabelY = 148; }
    @Override public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractBackground(graphics, mouseX, mouseY, delta);
        int x = leftPos, y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xffc6c6c6);
        graphics.fill(x, y, x + imageWidth, y + 2, 0xffffffff);
        graphics.fill(x, y, x + 2, y + imageHeight, 0xffffffff);
        graphics.fill(x, y + imageHeight - 2, x + imageWidth, y + imageHeight, 0xff555555);
        graphics.fill(x + imageWidth - 2, y, x + imageWidth, y + imageHeight, 0xff555555);
        for (int col = 0; col < 9; col++) {
            slot(graphics, x + 7 + col * 18, y + 29);
            for (int row = 0; row < 3; row++) {
                slot(graphics, x + 7 + col * 18, y + 87 + row * 18);
                slot(graphics, x + 7 + col * 18, y + 159 + row * 18);
            }
            slot(graphics, x + 7 + col * 18, y + 217);
        }
        graphics.fill(x + 76, y + 56, x + 99, y + 62, 0xff555555);
        graphics.fill(x + 77, y + 57, x + 98, y + 61, 0xff8b8b8b);
        int filled = Math.clamp(menu.progress(), 0, 21);
        if (filled > 0) graphics.fill(x + 77, y + 57, x + 77 + filled, y + 61, 0xffeeeeee);
    }
    private void slot(GuiGraphicsExtractor graphics, int x, int y) { graphics.blit(RenderPipelines.GUI_TEXTURED, CHEST, x, y, 7, 17, 18, 18, 256, 256); }
    @Override protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractLabels(graphics, mouseX, mouseY);
        graphics.text(font, Component.translatable("gui.voidsalvage.salvager.input"), 8, 19, 0xff404040, false);
        graphics.text(font, Component.translatable("gui.voidsalvage.salvager.output"), 8, 77, 0xff404040, false);
    }
}
