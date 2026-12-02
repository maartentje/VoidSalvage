package be.maarten.voidsalvage;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

/** Server-side, on-demand checks for candidate columns, not a world classification. */
public final class VoidSalvageLocations {
    public enum Result { VALID, BLOCKED_COLUMN, UNLOADED_CHUNK, OUTSIDE_BUILD_HEIGHT, INVALID_DIMENSION }
    public record ColumnResult(Result result, int heightmapChecks, int blockChecks) {}
    public record ScanResult(int checked, int valid, int heightmapChecks, int blockChecks, Map<Result, Integer> results) {}

    // Diagnostic sampling pattern only; not a gameplay spawn or collection range.
    public static final int DETECTION_RADIUS = 8;
    private static final int[][] OFFSETS = {
            {4, 0}, {-4, 0}, {0, 4}, {0, -4}, {4, 4}, {4, -4}, {-4, 4}, {-4, -4},
            {8, 0}, {-8, 0}, {0, 8}, {0, -8}, {5, 5}, {5, -5}, {-5, 5}, {-5, -5}
    };

    private VoidSalvageLocations() {}

    public static boolean isDimensionAllowed(ServerLevel level) {
        return VoidSalvageConfig.ALLOWED_DIMENSIONS.get().contains(level.dimension().identifier().toString());
    }

    /** Checks a loaded candidate column down to and including the dimension's minimum Y. */
    public static ColumnResult checkColumn(ServerLevel level, BlockPos candidate) {
        if (!isDimensionAllowed(level)) return new ColumnResult(Result.INVALID_DIMENSION, 0, 0);
        return checkAllowedColumn(level, candidate);
    }

    private static ColumnResult checkAllowedColumn(ServerLevel level, BlockPos candidate) {
        if (level.isOutsideBuildHeight(candidate)) return new ColumnResult(Result.OUTSIDE_BUILD_HEIGHT, 0, 0);
        LevelChunk chunk = level.getChunkSource().getChunkNow(candidate.getX() >> 4, candidate.getZ() >> 4);
        if (chunk == null) return new ColumnResult(Result.UNLOADED_CHUNK, 0, 0);
        int heightmapChecks = 0;
        // Avoid getHeight's expensive implicit heightmap priming if a map is absent.
        if (chunk.hasPrimedHeightmap(Heightmap.Types.WORLD_SURFACE)) {
            heightmapChecks++;
            int highest = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, candidate.getX(), candidate.getZ());
            if (highest < level.getMinY()) return new ColumnResult(Result.VALID, heightmapChecks, 0);
            if (highest <= candidate.getY()) return new ColumnResult(Result.BLOCKED_COLUMN, heightmapChecks, 0);
        }
        // The highest block may be above the candidate. Skip entirely empty chunk sections.
        BlockPos.MutableBlockPos pos = candidate.mutable();
        int checks = 0;
        for (int y = candidate.getY(); y >= level.getMinY();) {
            if (chunk.getSection(chunk.getSectionIndex(y)).hasOnlyAir()) {
                y = (y & ~15) - 1;
                continue;
            }
            pos.setY(y);
            checks++;
            if (!chunk.getBlockState(pos).isAir()) return new ColumnResult(Result.BLOCKED_COLUMN, heightmapChecks, checks);
            y--;
        }
        return new ColumnResult(Result.VALID, heightmapChecks, checks);
    }

    /** Samples at player height on demand; callers can also choose their own candidates. */
    public static ScanResult scanNearby(ServerLevel level, BlockPos origin) {
        Map<Result, Integer> results = new EnumMap<>(Result.class);
        if (!isDimensionAllowed(level)) return new ScanResult(0, 0, 0, 0, Map.of());
        int heightmapChecks = 0;
        int checks = 0;
        for (int[] offset : OFFSETS) {
            ColumnResult column = checkAllowedColumn(level, origin.offset(offset[0], 0, offset[1]));
            results.merge(column.result(), 1, Integer::sum);
            heightmapChecks += column.heightmapChecks();
            checks += column.blockChecks();
        }
        return new ScanResult(OFFSETS.length, results.getOrDefault(Result.VALID, 0), heightmapChecks, checks, Map.copyOf(results));
    }
}
