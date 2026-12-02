package be.maarten.voidsalvage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

public record SalvagerRecipe(Ingredient ingredient, List<Output> outputs, int duration) implements Recipe<SingleRecipeInput> {
    public record Output(ItemStackTemplate stack, double chance) {
        public static final MapCodec<Output> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ItemStackTemplate.MAP_CODEC.forGetter(Output::stack),
                Codec.doubleRange(0.0, 1.0).optionalFieldOf("chance", 1.0).forGetter(Output::chance)
        ).apply(instance, Output::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Output> STREAM_CODEC = StreamCodec.composite(
                ItemStackTemplate.STREAM_CODEC, Output::stack, ByteBufCodecs.DOUBLE, Output::chance, Output::new);
    }
    public static final MapCodec<SalvagerRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC.fieldOf("ingredient").forGetter(SalvagerRecipe::ingredient),
            Output.CODEC.codec().listOf().validate(list -> {
                if (list.isEmpty()) return com.mojang.serialization.DataResult.error(() -> "At least one output is required");
                return com.mojang.serialization.DataResult.success(list);
            }).fieldOf("outputs").forGetter(SalvagerRecipe::outputs),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("duration", 40).forGetter(SalvagerRecipe::duration)
    ).apply(instance, SalvagerRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, SalvagerRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, SalvagerRecipe::ingredient,
            Output.STREAM_CODEC.apply(ByteBufCodecs.list()), SalvagerRecipe::outputs,
            ByteBufCodecs.VAR_INT, SalvagerRecipe::duration, SalvagerRecipe::new);
    public SalvagerRecipe { outputs = List.copyOf(outputs); }
    @Override public boolean matches(SingleRecipeInput input, Level level) { return !input.item().isEmpty() && ingredient.test(input.item()); }
    @Override public ItemStack assemble(SingleRecipeInput input) { return outputs.getFirst().stack().create(); }
    @Override public boolean showNotification() { return false; }
    @Override public boolean isSpecial() { return true; }
    @Override public String group() { return ""; }
    @Override public RecipeSerializer<SalvagerRecipe> getSerializer() { return VoidSalvage.SALVAGER_RECIPE_SERIALIZER.get(); }
    @Override public RecipeType<SalvagerRecipe> getType() { return VoidSalvage.SALVAGER_RECIPE_TYPE.get(); }
    @Override public PlacementInfo placementInfo() { return PlacementInfo.create(ingredient); }
    @Override public RecipeBookCategory recipeBookCategory() { return RecipeBookCategories.CRAFTING_MISC; }
}
