package be.maarten.voidsalvage;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ItemClusterRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

public class FloatingJunkRenderer extends EntityRenderer<FloatingJunk, ItemClusterRenderState> {
    private final ItemModelResolver resolver;

    public FloatingJunkRenderer(EntityRendererProvider.Context context) {
        super(context);
        resolver = context.getItemModelResolver();
    }

    @Override public ItemClusterRenderState createRenderState() { return new ItemClusterRenderState(); }
    @Override public void extractRenderState(FloatingJunk entity, ItemClusterRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        if (state.outlineColor != 0) state.outlineColor = ClientJunkFeedback.color(entity);
        state.extractItemGroupRenderState(entity, entity.item(), resolver);
    }

    @Override public void submit(ItemClusterRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(state.ageInTicks * 2.0F));
        state.item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }
}
