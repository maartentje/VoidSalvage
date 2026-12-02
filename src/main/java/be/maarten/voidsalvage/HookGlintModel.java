package be.maarten.voidsalvage;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4fc;
import org.jspecify.annotations.Nullable;

/** Adds vanilla foil to a render-only stack copy, never to the inventory stack. */
public record HookGlintModel(ItemModel delegate) implements ItemModel {
    @Override public void update(ItemStackRenderState output, ItemStack stack, ItemModelResolver resolver,
                                 ItemDisplayContext display, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        if (owner != null && owner.asLivingEntity() instanceof Player player &&
                stack == player.getMainHandItem() && HookGlintPayload.isClientActive(player.getId())) {
            ItemStack visual = stack.copy();
            visual.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            delegate.update(output, visual, resolver, display, level, owner, seed);
        } else {
            delegate.update(output, stack, resolver, display, level, owner, seed);
        }
    }

    public record Unbaked(ItemModel.Unbaked model) implements ItemModel.Unbaked {
        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(instance ->
                instance.group(ItemModels.CODEC.fieldOf("model").forGetter(Unbaked::model)).apply(instance, Unbaked::new));
        @Override public MapCodec<Unbaked> type() { return CODEC; }
        @Override public void resolveDependencies(ResolvableModel.Resolver resolver) { model.resolveDependencies(resolver); }
        @Override public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transformation) {
            return new HookGlintModel(model.bake(context, transformation));
        }
    }
}
