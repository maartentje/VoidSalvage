package be.maarten.voidsalvage.jei;

import be.maarten.voidsalvage.CrateRewardsPayload;
import be.maarten.voidsalvage.VoidSalvage;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class CrateJeiCategory implements IRecipeCategory<CrateJeiCategory.Page> {
    public static final IRecipeType<Page> TYPE = IRecipeType.create(VoidSalvage.MODID, "crate_rewards", Page.class);
    private static final int PAGE_SIZE = 9;
    private final IDrawable icon;
    public static final class Page {
        final CrateRewardsPayload.Entry crate;
        final int index, count;
        Page(CrateRewardsPayload.Entry crate, int index, int count) { this.crate = crate; this.index = index; this.count = count; }
        List<Identifier> items() { return crate.items().subList(index * PAGE_SIZE, Math.min(crate.items().size(), (index + 1) * PAGE_SIZE)); }
    }
    public static List<Page> pages(CrateRewardsPayload payload) {
        if (payload == null) return List.of();
        List<Page> pages = new ArrayList<>();
        for (var crate : payload.crates()) {
            int count = Math.max(1, (crate.items().size() + PAGE_SIZE - 1) / PAGE_SIZE);
            for (int i = 0; i < count; i++) pages.add(new Page(crate, i, count));
        }
        return List.copyOf(pages);
    }
    public CrateJeiCategory(IGuiHelper helper) { icon = helper.createDrawableIngredient(VanillaTypes.ITEM_STACK, VoidSalvage.SUPPLY_CRATES.getFirst().get().getDefaultInstance()); }
    @Override public IRecipeType<Page> getRecipeType() { return TYPE; }
    @Override public Component getTitle() { return Component.translatable("jei.voidsalvage.crate_rewards"); }
    @Override public int getWidth() { return 132; }
    @Override public int getHeight() { return 88; }
    @Override public IDrawable getIcon() { return icon; }
    @Override public void setRecipe(IRecipeLayoutBuilder builder, Page page, IFocusGroup focuses) {
        if (BuiltInRegistries.ITEM.containsKey(page.crate.crate())) builder.addInputSlot(8, 24).setStandardSlotBackground().add(BuiltInRegistries.ITEM.getValue(page.crate.crate()));
        var items = page.items();
        for (int i = 0; i < items.size(); i++) {
            var item = items.get(i);
            if (BuiltInRegistries.ITEM.containsKey(item)) builder.addOutputSlot(62 + (i % 3) * 18, 6 + (i / 3) * 18)
                    .setStandardSlotBackground().add(BuiltInRegistries.ITEM.getValue(item))
                    .addRichTooltipCallback((slot, tooltip) -> {
                        var detail = page.crate.details().get(item);
                        tooltip.add(Component.translatable("jei.voidsalvage.crate_rewards.weight", detail == null || detail.weight().isEmpty() ? "?" : detail.weight()));
                        tooltip.add(Component.translatable("jei.voidsalvage.crate_rewards.quantity", detail == null || detail.quantity().isEmpty() ? "?" : detail.quantity()));
                        tooltip.add(Component.translatable("jei.voidsalvage.crate_rewards.possible"));
                    });
        }
    }
    @Override public void draw(Page page, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        graphics.text(font, "->", 36, 28, 0xff404040, false);
        graphics.text(font, Component.translatable("jei.voidsalvage.crate_rewards.rolls", page.crate.rolls().isEmpty() ? "?" : page.crate.rolls()), 8, 64, 0xff404040, false);
        if (page.crate.incomplete()) graphics.text(font, Component.translatable("jei.voidsalvage.crate_rewards.incomplete"), 8, 76, 0xff666666, false);
        if (page.count > 1) graphics.text(font, (page.index + 1) + "/" + page.count, 109, 64, 0xff404040, false);
    }
}
