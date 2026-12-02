package be.maarten.voidsalvage;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.jspecify.annotations.Nullable;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SalvagerBlock extends BaseEntityBlock {
    public static final MapCodec<SalvagerBlock> CODEC = simpleCodec(SalvagerBlock::new);
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = Shapes.or(Block.box(2, 0, 2, 14, 7, 14), Block.box(1, 7, 1, 15, 9, 15),
            Block.box(2, 9, 2, 4, 15, 4), Block.box(12, 9, 2, 14, 15, 4),
            Block.box(2, 9, 12, 4, 15, 14), Block.box(12, 9, 12, 14, 15, 14), Block.box(1, 15, 1, 15, 16, 15));
    private static final VoxelShape NORTH_SHAPE = Shapes.or(SHAPE, Block.box(14, 3, 5, 16, 7, 10));
    private static final VoxelShape EAST_SHAPE = Shapes.or(SHAPE, Block.box(6, 3, 14, 11, 7, 16));
    private static final VoxelShape SOUTH_SHAPE = Shapes.or(SHAPE, Block.box(0, 3, 6, 2, 7, 11));
    private static final VoxelShape WEST_SHAPE = Shapes.or(SHAPE, Block.box(5, 3, 0, 10, 7, 2));
    public SalvagerBlock(BlockBehaviour.Properties properties) { super(properties); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)); }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) { case EAST -> EAST_SHAPE; case SOUTH -> SOUTH_SHAPE; case WEST -> WEST_SHAPE; default -> NORTH_SHAPE; };
    }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return getShape(state, level, pos, context); }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof SalvagerBlockEntity entity) player.openMenu(entity);
        return InteractionResult.SUCCESS;
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new SalvagerBlockEntity(pos, state); }
    @Override public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, VoidSalvage.SALVAGER_ENTITY.get(), SalvagerBlockEntity::tick);
    }
}
