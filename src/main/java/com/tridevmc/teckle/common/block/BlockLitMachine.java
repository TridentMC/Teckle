package com.tridevmc.teckle.common.block;

import com.tridevmc.teckle.common.tile.TileLitNetworkMember;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;

import javax.annotation.Nullable;
import java.util.function.BiFunction;
import java.util.function.Consumer;

/**
 * A directional block that lights up while working, used by the sorting machine and retriever.
 */
public class BlockLitMachine<T extends TileLitNetworkMember> extends BlockTeckleEntity {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private final Class<T> tileType;
    private final Consumer<T> onPulse;

    public BlockLitMachine(Properties properties, BiFunction<BlockPos, BlockState, BlockEntity> blockEntityFactory,
                           Class<T> tileType, Consumer<T> onPulse) {
        super(properties, blockEntityFactory);
        this.tileType = tileType;
        this.onPulse = onPulse;
        this.registerDefaultState(this.defaultBlockState().setValue(FACING, Direction.UP).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction direction = context.getNearestLookingDirection().getOpposite();
        if (context.isSecondaryUseActive()) direction = direction.getOpposite();
        return this.defaultBlockState().setValue(FACING, direction);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
        if (level.isClientSide())
            return;

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (tileType.isInstance(blockEntity)) {
            T tile = tileType.cast(blockEntity);
            if (tile.updatePower(level.hasNeighborSignal(pos)))
                onPulse.accept(tile);
        }
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}