package be.maarten.voidsalvage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.debug.DebugValueAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Local-only visualization; no world mutations or particles. */
public final class ReceiverRangeView implements DebugRenderer.SimpleDebugRenderer {
    private static @Nullable BlockPos position;
    private static @Nullable ResourceKey<Level> dimension;
    private static int initialRange;
    private final Minecraft minecraft;
    public ReceiverRangeView(Minecraft minecraft) { this.minecraft = minecraft; }
    public static boolean toggle(BlockPos pos, int range) {
        var client = Minecraft.getInstance();
        if (client.level == null) return false;
        if (pos.equals(position) && client.level.dimension().equals(dimension)) { clear(); return false; }
        position = pos.immutable(); dimension = client.level.dimension(); initialRange = range;
        return true;
    }
    public static void clear() { position = null; dimension = null; initialRange = 0; }
    @Override public void emitGizmos(double camX, double camY, double camZ, DebugValueAccess debugValues, Frustum frustum, float partialTicks) {
        if (position == null) return;
        if (minecraft.level == null || minecraft.player == null || !minecraft.level.dimension().equals(dimension)) { clear(); return; }
        Integer synced = HookSettingsPayload.clientReceiverRange();
        int range = synced == null ? initialRange : synced;
        double limit = Math.max(64, range + 32);
        if (minecraft.player.distanceToSqr(position.getX() + 0.5, position.getY() + 0.5, position.getZ() + 0.5) > limit * limit
                || !minecraft.level.hasChunkAt(position) || !minecraft.level.getBlockState(position).is(VoidSalvage.SALVAGE_RECEIVER.get())) { clear(); return; }
        int segments = Math.max(64, Math.min(256, range * 4));
        double x = position.getX() + 0.5, y = position.getY() + 1.05, z = position.getZ() + 0.5;
        for (int i = 0; i < segments; i++) {
            double a = 2 * Math.PI * i / segments, b = 2 * Math.PI * (i + 1) / segments;
            Gizmos.line(new Vec3(x + range * Math.cos(a), y, z + range * Math.sin(a)),
                    new Vec3(x + range * Math.cos(b), y, z + range * Math.sin(b)), 0xff42e8d0, 3.0F).setAlwaysOnTop();
        }
    }
}
