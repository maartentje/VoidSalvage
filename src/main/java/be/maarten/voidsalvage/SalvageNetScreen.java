package be.maarten.voidsalvage;

import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class SalvageNetScreen extends AbstractContainerScreen<SalvageNetMenu> {
    private static final Identifier CHEST = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
    public SalvageNetScreen(SalvageNetMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 238);
        inventoryLabelY = 142;
    }
    @Override public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractBackground(graphics, mouseX, mouseY, delta);
        int x = leftPos, y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xffc6c6c6);
        graphics.fill(x, y, x + imageWidth, y + 2, 0xffffffff);
        graphics.fill(x, y, x + 2, y + imageHeight, 0xffffffff);
        graphics.fill(x, y + imageHeight - 2, x + imageWidth, y + imageHeight, 0xff555555);
        graphics.fill(x + imageWidth - 2, y, x + imageWidth, y + imageHeight, 0xff555555);
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) {
            slot(graphics, x + 7 + col * 18, y + 77 + row * 18);
            slot(graphics, x + 7 + col * 18, y + 153 + row * 18);
        }
        for (int col = 0; col < 9; col++) slot(graphics, x + 7 + col * 18, y + 211);
    }
    private void slot(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, CHEST, x, y, 7, 17, 18, 18, 256, 256);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractLabels(graphics, mouseX, mouseY);
        String[] statuses = {"active", "obstructed", "full", "invalid"};
        int state = Math.clamp(menu.value(0), 0, 3);
        Component label = Component.translatable("gui.voidsalvage.net.status_label");
        int[] colors = {0xff26752e, 0xffb52b2b, 0xffa05a00, 0xff555555};
        graphics.text(font, label, 8, 18, 0xff404040, false);
        graphics.text(font, Component.translatable("gui.voidsalvage.net." + statuses[state]), 8 + font.width(label), 18, colors[state], false);
        graphics.fill(8, 30, 168, 31, 0xffaaaaaa);
        graphics.text(font, Component.translatable("gui.voidsalvage.net.rarities").withStyle(ChatFormatting.BOLD), 8, 34, 0xff404040, false);
        rarity(graphics, "common", 7, 8, 46, 0xff303030);
        rarity(graphics, "uncommon", 8, 88, 46, 0xff806000);
        rarity(graphics, "rare", 9, 8, 58, 0xff006b7a);
        rarity(graphics, "epic", 10, 88, 58, 0xff982598);
    }
    private void rarity(GuiGraphicsExtractor graphics, String key, int index, int x, int y, int color) {
        graphics.text(font, Component.translatable("gui.voidsalvage.net." + key, String.format(Locale.ROOT, "%.1f", menu.value(index) / 100.0)), x, y, color, false);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        String[] statuses = {"active", "obstructed", "full", "invalid"};
        int state = Math.clamp(menu.value(0), 0, 3);
        int x = leftPos + 8 + font.width(Component.translatable("gui.voidsalvage.net.status_label"));
        int width = font.width(Component.translatable("gui.voidsalvage.net." + statuses[state]));
        if (mouseX >= x && mouseX < x + width && mouseY >= topPos + 18 && mouseY < topPos + 18 + font.lineHeight) {
            graphics.setTooltipForNextFrame(Component.translatable("gui.voidsalvage.net.clearance", menu.value(4), menu.value(5)), mouseX, mouseY);
        }
    }
}
