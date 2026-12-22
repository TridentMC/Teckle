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

import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkEntryPoint;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.function.BiPredicate;

public interface IWorldNetworkAssistant<T> {

    /**
     * Called when a node is placed in the world, joins it to any neighbouring networks.
     */
    void onNodePlaced(ServerLevel level, BlockPos pos);

    /**
     * Called when a neighbouring block of a node changes.
     */
    void onNodeNeighbourChange(ServerLevel level, BlockPos pos, BlockPos neighbourPos);

    /**
     * Called before a node is removed from the world.
     */
    void onNodeBroken(ServerLevel level, BlockPos pos);

    default T insertData(@Nullable WorldNetworkEntryPoint entryPoint, BlockPos insertInto, T insertData, Map<String, Tag> additionalData, boolean networksInsertionOnly, boolean simulate) {
        return insertData(entryPoint, insertInto, insertData, additionalData, (node, face) -> true, networksInsertionOnly, simulate);
    }

    /**
     * Sends data into the network.
     *
     * @return anything that couldn't be inserted.
     */
    T insertData(@Nullable WorldNetworkEntryPoint entryPoint, BlockPos insertInto, T insertData, Map<String, Tag> additionalData, BiPredicate<WorldNetworkNode, Direction> endpointPredicate, boolean networksInsertionOnly, boolean simulate);
}