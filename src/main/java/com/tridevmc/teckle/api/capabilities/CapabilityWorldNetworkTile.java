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

package com.tridevmc.teckle.api.capabilities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.BlockCapability;

import javax.annotation.Nullable;

public class CapabilityWorldNetworkTile {

    public static final BlockCapability<WorldNetworkTile, Direction> NETWORK_TILE_CAPABILITY = BlockCapability.createSided(
            Identifier.fromNamespaceAndPath("teckle", "network_tile"), WorldNetworkTile.class);

    /**
     * Checks if the tile in the specified world at the specified position has a network tile cap.
     *
     * @param level the world to check in.
     * @param pos   the position of the tile.
     * @return true if present, false otherwise.
     */
    public static boolean isPositionNetworkTile(Level level, BlockPos pos, @Nullable Direction face) {
        return getNetworkTileAtPosition(level, pos, face) != null;
    }

    @Nullable
    public static WorldNetworkTile getNetworkTileAtPosition(Level level, BlockPos pos, @Nullable Direction face) {
        return level.getCapability(NETWORK_TILE_CAPABILITY, pos, face);
    }
}