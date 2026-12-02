package be.maarten.voidsalvage.jei;

import be.maarten.voidsalvage.SalvagerRecipe;
import be.maarten.voidsalvage.SalvagerRecipesPayload;
import be.maarten.voidsalvage.VoidSalvage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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
import net.minecraft.network.chat.Component;

public final class SalvagerJeiCategory implements IRecipeCategory<SalvagerJeiCategory.Page> {
    public static final IRecipeType<Page> TYPE = IRecipeType.create(VoidSalvage.MODID, "salvager", Page.class);
    private static final int PAGE_SIZE = 6;
    private final IDrawable icon;
    public static final class Page {
        final SalvagerRecipe recipe;
        final int index, count, duration;
        Page(SalvagerRecipe recipe, int index, int count, int duration) { this.recipe = recipe; this.index = index; this.count = count; this.duration = duration; }
        List<SalvagerRecipe.Output> outputs() { return recipe.outputs().subList(index * PAGE_SIZE, Math.min(recipe.outputs().size(), (index + 1) * PAGE_SIZE)); }
    }
    public static List<Page> pages(SalvagerRecipesPayload payload) {
        if (payload == null) return List.of();
        List<Page> pages = new ArrayList<>();
        for (var recipe : payload.recipes()) {
            int count = (recipe.outputs().size() + PAGE_SIZE - 1) / PAGE_SIZE;
            for (int i = 0; i < count; i++) pages.add(new Page(recipe, i, count, payload.duration()));
        }
        return List.copyOf(pages);
    }
    public SalvagerJeiCategory(IGuiHelper helper) { icon = helper.createDrawableIngredient(VanillaTypes.ITEM_STACK, VoidSalvage.SALVAGER_ITEM.get().getDefaultInstance()); }
    @Override public IRecipeType<Page> getRecipeType() { return TYPE; }
    @Override public Component getTitle() { return Component.translatable("jei.voidsalvage.salvager"); }
    @Override public int getWidth() { return 176; }
    @Override public int getHeight() { return 100; }
    @Override public IDrawable getIcon() { return icon; }
    private static String percent(double chance) { return String.format(Locale.ROOT, "%.2f", chance * 100).replaceAll("\\.?0+$", "") + "%"; }
    @Override public void setRecipe(IRecipeLayoutBuilder builder, Page page, IFocusGroup focuses) {
        builder.addInputSlot(8, 30).setStandardSlotBackground().add(page.recipe.ingredient());
        var outputs = page.outputs();
        for (int i = 0; i < outputs.size(); i++) {
            var output = outputs.get(i);
            builder.addOutputSlot(68 + (i % 3) * 36, 8 + (i / 3) * 35).setStandardSlotBackground().add(output.stack())
                    .addRichTooltipCallback((slot, tooltip) -> {
                        tooltip.add(Component.translatable("jei.voidsalvage.salvager.chance", percent(output.chance())));
                        tooltip.add(Component.translatable("jei.voidsalvage.salvager.quantity", output.stack().count()));
                        tooltip.add(Component.translatable("jei.voidsalvage.salvager.independent"));
                    });
        }
    }
    @Override public void draw(Page page, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        graphics.text(font, "->", 37, 34, 0xff404040, false);
        for (int i = 0; i < page.outputs().size(); i++) graphics.text(font, percent(page.outputs().get(i).chance()), 64 + (i % 3) * 36, 26 + (i / 3) * 35, 0xff404040, false);
        graphics.text(font, Component.translatable("jei.voidsalvage.salvager.duration", page.duration), 8, 82, 0xff404040, false);
        if (page.count > 1) graphics.text(font, (page.index + 1) + "/" + page.count, 145, 82, 0xff404040, false);
    }
}
