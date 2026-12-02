package be.maarten.voidsalvage.jei;

import be.maarten.voidsalvage.JunkPoolPayload;
import be.maarten.voidsalvage.JunkRarity;
import be.maarten.voidsalvage.VoidSalvage;
import be.maarten.voidsalvage.SalvagerRecipesPayload;
import be.maarten.voidsalvage.CrateRewardsPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

@JeiPlugin
public final class VoidSalvageJei implements IModPlugin {
    private static final IRecipeType<Page> TYPE = IRecipeType.create(VoidSalvage.MODID, "void_salvaging", Page.class);
    private static final int PAGE_SIZE = 24;
    private IJeiRuntime runtime;
    private List<Page> pages = List.of();
    private JunkPoolPayload displayed;
    private List<SalvagerJeiCategory.Page> salvagerPages = List.of();
    private SalvagerRecipesPayload displayedSalvager;
    private List<CrateJeiCategory.Page> cratePages = List.of();
    private CrateRewardsPayload displayedCrates;

    // Identity equality is intentional: old pages must remain hidden when replaced.
    public static final class Page {
        final JunkRarity rarity;
        final List<Item> items;
        final int index, total;
        Page(JunkRarity rarity, List<Item> items, int index, int total) {
            this.rarity = rarity; this.items = items; this.index = index; this.total = total;
        }
    }
    @Override public Identifier getPluginUid() { return Identifier.fromNamespaceAndPath(VoidSalvage.MODID, "jei"); }
    @Override public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new Category(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new SalvagerJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new CrateJeiCategory(registration.getJeiHelpers().getGuiHelper()));
    }
    @Override public void registerRecipes(IRecipeRegistration registration) {
        displayed = JunkPoolPayload.clientSnapshot();
        pages = makePages(displayed);
        registration.addRecipes(TYPE, pages);
        displayedSalvager = SalvagerRecipesPayload.clientSnapshot();
        salvagerPages = SalvagerJeiCategory.pages(displayedSalvager);
        registration.addRecipes(SalvagerJeiCategory.TYPE, salvagerPages);
        displayedCrates = CrateRewardsPayload.clientSnapshot();
        cratePages = CrateJeiCategory.pages(displayedCrates);
        registration.addRecipes(CrateJeiCategory.TYPE, cratePages);
    }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(TYPE, VoidSalvage.CRUDE_HOOK.get(), VoidSalvage.REINFORCED_HOOK.get(), VoidSalvage.SUPERIOR_HOOK.get(), VoidSalvage.SALVAGE_NET_ITEM.get());
        registration.addCraftingStation(SalvagerJeiCategory.TYPE, VoidSalvage.SALVAGER_ITEM.get());
    }
    @Override public void onRuntimeAvailable(IJeiRuntime runtime) {
        this.runtime = runtime;
        JunkPoolPayload.onClientChanged(this::refresh);
        SalvagerRecipesPayload.onClientChanged(this::refreshSalvager);
        CrateRewardsPayload.onClientChanged(this::refreshCrates);
        refresh();
        refreshSalvager();
        refreshCrates();
    }
    @Override public void onRuntimeUnavailable() {
        JunkPoolPayload.onClientChanged(() -> {});
        SalvagerRecipesPayload.onClientChanged(() -> {});
        CrateRewardsPayload.onClientChanged(() -> {});
        runtime = null; displayed = null; pages = List.of();
        displayedSalvager = null; salvagerPages = List.of();
        displayedCrates = null; cratePages = List.of();
    }
    private void refreshCrates() {
        var current = CrateRewardsPayload.clientSnapshot();
        if (runtime == null || displayedCrates == current) return;
        var manager = runtime.getRecipeManager();
        manager.hideRecipes(CrateJeiCategory.TYPE, cratePages);
        cratePages = CrateJeiCategory.pages(current);
        manager.addRecipes(CrateJeiCategory.TYPE, cratePages);
        displayedCrates = current;
    }
    private void refreshSalvager() {
        var current = SalvagerRecipesPayload.clientSnapshot();
        if (runtime == null || displayedSalvager == current) return;
        var manager = runtime.getRecipeManager();
        manager.hideRecipes(SalvagerJeiCategory.TYPE, salvagerPages);
        salvagerPages = SalvagerJeiCategory.pages(current);
        manager.addRecipes(SalvagerJeiCategory.TYPE, salvagerPages);
        displayedSalvager = current;
    }
    private void refresh() {
        JunkPoolPayload current = JunkPoolPayload.clientSnapshot();
        if (runtime == null || java.util.Objects.equals(displayed, current)) return;
        var manager = runtime.getRecipeManager();
        manager.hideRecipes(TYPE, pages);
        pages = makePages(current);
        manager.addRecipes(TYPE, pages);
        displayed = current;
    }
    private static List<Page> makePages(JunkPoolPayload payload) {
        if (payload == null) return List.of();
        List<Page> pages = new ArrayList<>();
        for (JunkRarity rarity : JunkRarity.values()) {
            List<Item> items = payload.entries().stream().filter(e -> e.rarity() == rarity && BuiltInRegistries.ITEM.containsKey(e.item()))
                    .map(e -> BuiltInRegistries.ITEM.getValue(e.item())).toList();
            int total = (items.size() + PAGE_SIZE - 1) / PAGE_SIZE;
            for (int i = 0; i < total; i++) pages.add(new Page(rarity, List.copyOf(items.subList(i * PAGE_SIZE, Math.min(items.size(), (i + 1) * PAGE_SIZE))), i + 1, total));
        }
        return List.copyOf(pages);
    }
    private static final class Category implements IRecipeCategory<Page> {
        private final IDrawable icon;
        Category(IGuiHelper helper) { icon = helper.createDrawableIngredient(VanillaTypes.ITEM_STACK, VoidSalvage.CRUDE_HOOK.get().getDefaultInstance()); }
        @Override public IRecipeType<Page> getRecipeType() { return TYPE; }
        @Override public Component getTitle() { return Component.literal("Void Salvaging"); }
        @Override public int getWidth() { return 144; }
        @Override public int getHeight() { return 108; }
        @Override public IDrawable getIcon() { return icon; }
        @Override public void setRecipe(IRecipeLayoutBuilder builder, Page page, IFocusGroup focuses) {
            for (int i = 0; i < page.items.size(); i++) builder.addOutputSlot(18 + (i % 6) * 18, 17 + (i / 6) * 18).addItemStack(page.items.get(i).getDefaultInstance());
        }
        @Override public void draw(Page page, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
            var font = Minecraft.getInstance().font;
            String name = page.rarity.name().toLowerCase(Locale.ROOT);
            name = Character.toUpperCase(name.charAt(0)) + name.substring(1);
            if (page.total > 1) name += " - Page " + page.index + "/" + page.total;
            int color = switch (page.rarity) { case COMMON -> 0xff404040; case UNCOMMON -> 0xffaa8800; case RARE -> 0xff008b9b; case EPIC -> 0xffaa33aa; };
            graphics.text(font, name, (144 - font.width(name)) / 2, 3, color, false);
            String note = "Chances depend on height";
            graphics.text(font, note, (144 - font.width(note)) / 2, 95, 0xff555555, false);
        }
    }
}
