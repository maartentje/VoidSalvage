package be.maarten.voidsalvage;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;

/** On-demand clearance check for a two-block Salvage Net controller. */
public final class SalvageNetClearance {
    private SalvageNetClearance() {}

    /**
     * Counts consecutive air blocks below the hanging part (two blocks below the
     * controller is the first checked position). Stops at a non-air block, the requested
     * limit. Space below the minimum build height counts as clear. An unloaded column is treated as blocked.
     * Call on a periodic schedule or block update, not on every tick.
     */
    public static int count(ServerLevel level, BlockPos controller, int required) {
        if (required <= 0) return 0;
        LevelChunk chunk = level.getChunkSource().getChunkNow(controller.getX() >> 4, controller.getZ() >> 4);
        if (chunk == null) return 0;
        BlockPos.MutableBlockPos pos = controller.mutable();
        return SalvageNetClearanceMath.count(controller.getY(), level.getMinY(), level.getMaxY(), required,
                y -> chunk.getBlockState(pos.setY(y)).isAir());
    }
}
