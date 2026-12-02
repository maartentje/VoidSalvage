package be.maarten.voidsalvage;

import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Shared targeting rules. Clients use them for feedback; future actions must validate on the server. */
public final class JunkTargeting {
    private static final double MARGIN = 0.35;
    private JunkTargeting() {}

    public static Vec3 center(FloatingJunk junk) { return junk.getBoundingBox().getCenter(); }
    public static double distance(Player player, FloatingJunk junk) { return player.getEyePosition().distanceTo(center(junk)); }
    public static List<FloatingJunk> nearby(Player player, double radius) {
        Vec3 eye = player.getEyePosition();
        return player.level().getEntitiesOfClass(FloatingJunk.class, new AABB(eye, eye).inflate(radius), junk -> !junk.isRemoved());
    }

    public static FloatingJunk findTarget(Player player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 direction = player.getViewVector(1.0F).normalize();
        Vec3 end = eye.add(direction.scale(range));
        FloatingJunk best = null;
        double bestAngle = Double.POSITIVE_INFINITY;
        double bestDistance = Double.POSITIVE_INFINITY;
        for (FloatingJunk junk : nearby(player, range)) {
            if (junk.retrieverId() != 0) continue;
            Vec3 center = center(junk);
            Vec3 delta = center.subtract(eye);
            double distance = delta.length();
            if (distance > range || distance < 1.0E-6 || delta.dot(direction) <= 0) continue;
            if (junk.getBoundingBox().inflate(MARGIN).clip(eye, end).isEmpty()) continue;
            double angle = 1.0 - delta.normalize().dot(direction);
            if (angle > bestAngle || (angle == bestAngle && distance > bestDistance)) continue;
            if (!clearPath(player, eye, center)) continue;
            if (angle == bestAngle && distance == bestDistance && best != null && junk.getUUID().compareTo(best.getUUID()) >= 0) continue;
            best = junk;
            bestAngle = angle;
            bestDistance = distance;
        }
        return best;
    }

    public static boolean clearPath(Player player, Vec3 from, Vec3 to) {
        return loadedPath(player, from, to) && player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }

    // Never raycast through an unloaded chunk, including on a future server-side caller.
    private static boolean loadedPath(Player player, Vec3 start, Vec3 end) {
        return BlockGetter.traverseBlocks(start, end, player.level(),
                (level, pos) -> level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4) ? null : Boolean.FALSE,
                level -> Boolean.TRUE);
    }
}
