package be.maarten.voidsalvage;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import org.jspecify.annotations.Nullable;

public class SalvageNetBlock extends BaseEntityBlock {
    public static final MapCodec<SalvageNetBlock> CODEC = simpleCodec(SalvageNetBlock::new);
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    private static final VoxelShape CONTROLLER_SHAPE = Block.box(0, 4, 0, 16, 12, 16);
    private static final VoxelShape NET_SHAPE = Block.box(1, 0, 1, 15, 16, 15);
    private static final VoxelShape NET_COLLISION = Shapes.or(
            Block.box(1, 0, 1, 15, 1, 15),
            Block.box(1, 1, 1, 15, 16, 2), Block.box(1, 1, 14, 15, 16, 15),
            Block.box(1, 1, 2, 2, 16, 14), Block.box(14, 1, 2, 15, 16, 14));

    public SalvageNetBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HALF, DoubleBlockHalf.UPPER));
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(HALF); }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? NET_SHAPE : CONTROLLER_SHAPE;
    }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? NET_COLLISION : CONTROLLER_SHAPE;
    }
    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos lower = context.getClickedPos().below();
        Level level = context.getLevel();
        return !level.isOutsideBuildHeight(lower) && level.getWorldBorder().isWithinBounds(lower) && level.getBlockState(lower).isAir() ? defaultBlockState() : null;
    }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        level.setBlock(pos.below(), defaultBlockState().setValue(HALF, DoubleBlockHalf.LOWER), 3);
    }
    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        // Commands or other mods can change a half in place; do not retain a controller
        // block entity in a hanging part, and repair orphaned states on the next tick.
        if (!level.isClientSide()) {
            if (oldState.is(this) && oldState.getValue(HALF) == DoubleBlockHalf.UPPER && state.getValue(HALF) == DoubleBlockHalf.LOWER
                    && level.getBlockEntity(pos) instanceof SalvageNetBlockEntity net) {
                net.preRemoveSideEffects(pos, oldState);
                level.removeBlockEntity(pos);
            }
            level.scheduleTick(pos, this, 1);
        }
    }
    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        DoubleBlockHalf half = state.getValue(HALF);
        BlockPos otherPos = half == DoubleBlockHalf.UPPER ? pos.below() : pos.above();
        BlockState other = level.getBlockState(otherPos);
        if (!other.is(this) || other.getValue(HALF) == half) level.destroyBlock(pos, true);
    }
    @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                               Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        DoubleBlockHalf half = state.getValue(HALF);
        if (direction == (half == DoubleBlockHalf.UPPER ? Direction.DOWN : Direction.UP)) {
            return neighbor.is(this) && neighbor.getValue(HALF) != half ? state : Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighbor, random);
    }
    @Override public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && state.getValue(HALF) == DoubleBlockHalf.LOWER &&
                (player.preventsBlockDrops() || !player.hasCorrectToolForDrops(state, level, pos))) {
            BlockPos upperPos = pos.above();
            BlockState upper = level.getBlockState(upperPos);
            if (upper.is(this) && upper.getValue(HALF) == DoubleBlockHalf.UPPER) level.setBlock(upperPos, Blocks.AIR.defaultBlockState(), 35);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos upper = state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos : pos.above();
        if (level instanceof ServerLevel && level.getBlockEntity(upper) instanceof SalvageNetBlockEntity net) player.openMenu(net);
        return InteractionResult.SUCCESS;
    }
    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? new SalvageNetBlockEntity(pos, state) : null;
    }
    @Override public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || state.getValue(HALF) != DoubleBlockHalf.UPPER ? null : createTickerHelper(type, VoidSalvage.SALVAGE_NET_ENTITY.get(), SalvageNetBlockEntity::tick);
    }
}
