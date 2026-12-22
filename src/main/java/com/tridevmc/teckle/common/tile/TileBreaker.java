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

package com.tridevmc.teckle.common.tile;

import com.tridevmc.teckle.common.TeckleMod;
import com.tridevmc.teckle.common.TeckleObjects;
import com.tridevmc.teckle.common.tile.networktiles.NetworkTileBreaker;
import com.tridevmc.teckle.common.tile.networktiles.NetworkTileTransposer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class TileBreaker extends TileTransposer {

    public TileBreaker(BlockPos pos, BlockState state) {
        super(TeckleObjects.tileBreaker.get(), pos, state);
    }

    @Override
    protected NetworkTileTransposer createNetworkTile() {
        return new NetworkTileBreaker(level, worldPosition, null);
    }

    @Override
    protected int getPushCooldown() {
        return TeckleMod.CONFIG.breakerCooldown;
    }

    /**
     * Determine the data that will be sent as a traveller or dropped from the output.
     *
     * @param facing the output face.
     * @return the stack to use.
     */
    @Override
    protected List<ItemStack> getExtractionData(Direction facing) {
        // Check if the buffer is empty first...
        for (int i = 0; i < getBufferData().getHandler().getSlots(); i++) {
            if (!getBufferData().getHandler().getStackInSlot(i).isEmpty()) {
                return List.of(getBufferData().getHandler().extractItem(i, 1, false));
            }
        }

        BlockPos targetPos = worldPosition.relative(facing.getOpposite());
        BlockState state = level.getBlockState(targetPos);
        if (state.isAir() || state.getDestroySpeed(level, targetPos) < 0)
            return List.of();

        List<ItemStack> drops = Block.getDrops(state, (ServerLevel) level, targetPos, level.getBlockEntity(targetPos));
        level.destroyBlock(targetPos, false);
        return drops;
    }
}