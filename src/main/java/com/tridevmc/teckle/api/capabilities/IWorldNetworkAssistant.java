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

import com.tridevmc.teckle.api.INodeSelector;
import com.tridevmc.teckle.common.worldnetwork.common.NodeSelectors;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkEntryPoint;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nullable;
import java.util.Map;

/**
 * Primarily used to allow mods to interact with worldnetworks.
 * Whether that be hooks for node registration and detection or adding travellers to networks.
 *
 * @param <T>
 */
public interface IWorldNetworkAssistant<T> {

    /**
     * To be called on the placement of a node that is used in a worldnetwork.
     * Handles registration in the appropriate network.
     *
     * @param level the world the node is in.
     * @param pos   the in world position of the node.
     */
    void onNodePlaced(ServerLevel level, BlockPos pos);

    /**
     * To be called when the neighbour of a node changes.
     * Handles (de)registration in the appropriate network.
     *
     * @param level        the world the node is in.
     * @param pos          the in world position of the node.
     * @param neighbourPos the position of the change.
     */
    void onNodeNeighbourChange(ServerLevel level, BlockPos pos, BlockPos neighbourPos);

    /**
     * To be called when a node is destroyed.
     * De-registers the node and performs network validations if needed.
     *
     * @param level the world the node is in.
     * @param pos   the in world position of the node.
     */
    void onNodeBroken(ServerLevel level, BlockPos pos);

    default T insertData(@Nullable WorldNetworkEntryPoint entryPoint, BlockPos insertInto, T insertData, Map<String, Tag> additionalData, boolean networksInsertionOnly, boolean simulate) {
        return insertData(entryPoint, insertInto, insertData, additionalData, NodeSelectors.ANY, networksInsertionOnly, simulate);
    }

    /**
     * Inserts the given data into the appropriate network.
     *
     * @param entryPoint            the entry point node this data is coming from.
     * @param insertInto            the position we're trying to insert into.
     * @param insertData            the data we're inserting.
     * @param nodeSelector          decides which nodes the data can go to.
     * @param networksInsertionOnly
     * @param simulate
     * @return the remaining data that was not inserted.
     */
    T insertData(@Nullable WorldNetworkEntryPoint entryPoint, BlockPos insertInto, T insertData, Map<String, Tag> additionalData, INodeSelector nodeSelector, boolean networksInsertionOnly, boolean simulate);
}