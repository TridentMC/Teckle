/*
 *    Copyright 2017 Benjamin K (darkevilmac)
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */

package com.tridevmc.teckle.common.block;

import com.tridevmc.teckle.api.capabilities.CapabilityWorldNetworkTile;
import com.tridevmc.teckle.api.capabilities.WorldNetworkTile;
import com.tridevmc.teckle.common.helper.ItemHandlers;
import com.tridevmc.teckle.common.tile.TileItemTube;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BlockItemTube extends BlockTeckleEntity {

    /**
     * Set when the tube is a junction or an end, rather than a straight run.
     */
    public static final BooleanProperty NODE = BooleanProperty.create("node");

    public BlockItemTube(Properties properties) {
        super(properties, TileItemTube::new);
        BlockState state = this.defaultBlockState().setValue(NODE, true);
        for (BooleanProperty face : PipeBlock.PROPERTY_BY_DIRECTION.values()) {
            state = state.setValue(face, false);
        }
        this.registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        PipeBlock.PROPERTY_BY_DIRECTION.values().forEach(builder::add);
        builder.add(NODE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return getConnectedState(this.defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        // Capabilities can only be queried on a full level.
        return level instanceof Level fullLevel ? getConnectedState(state, fullLevel, pos) : state;
    }

    private BlockState getConnectedState(BlockState state, Level level, BlockPos pos) {
        int connections = 0;
        for (Direction direction : Direction.values()) {
            boolean connected = isConnected(level, pos, direction);
            state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(direction), connected);
            if (connected)
                connections++;
        }

        // Anything other than exactly two opposing connections is a node.
        boolean straight = false;
        for (Direction.Axis axis : Direction.Axis.values()) {
            straight |= connections == 2
                    && state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(axis.getPositive()))
                    && state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(axis.getNegative()));
        }

        return state.setValue(NODE, !straight);
    }

    private boolean isConnected(Level level, BlockPos pos, Direction direction) {
        BlockPos connectionPos = pos.relative(direction);
        Direction side = direction.getOpposite();
        if (level.getBlockEntity(connectionPos) == null)
            return false;

        if (ItemHandlers.isItemHandler(level, connectionPos, side))
            return true;

        WorldNetworkTile networkTile = CapabilityWorldNetworkTile.getNetworkTileAtPosition(level, connectionPos, side);
        return networkTile != null && networkTile.canConnectTo(side);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        float min = state.getValue(NODE) ? 3 : 4;
        float max = 16 - min;

        return Block.box(state.getValue(PipeBlock.WEST) ? 0 : min,
                state.getValue(PipeBlock.DOWN) ? 0 : min,
                state.getValue(PipeBlock.NORTH) ? 0 : min,
                state.getValue(PipeBlock.EAST) ? 16 : max,
                state.getValue(PipeBlock.UP) ? 16 : max,
                state.getValue(PipeBlock.SOUTH) ? 16 : max);
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state) {
        return Shapes.empty();
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hitResult) {
        if (stack.is(Items.MILK_BUCKET) && level.getBlockEntity(pos) instanceof TileItemTube tube) {
            if (!level.isClientSide())
                tube.setColour(null);
            return InteractionResult.SUCCESS;
        }

        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }
}