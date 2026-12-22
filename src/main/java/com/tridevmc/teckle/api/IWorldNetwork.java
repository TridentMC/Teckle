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

package com.tridevmc.teckle.api;

import com.tridevmc.teckle.common.worldnetwork.common.WorldNetwork;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import com.tridevmc.teckle.common.worldnetwork.common.node.NodeContainer;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

public interface IWorldNetwork {

    /**
     * Register a node to the network.
     *
     * @param node the node to register.
     */
    void registerNode(WorldNetworkNode node);

    /**
     * Unregister a node from the network.
     *
     * @param node the node to unregister.
     */
    void unregisterNode(WorldNetworkNode node);

    /**
     * Unregister any nodes at the given position.
     *
     * @param nodePosition the position of the node to unregister.
     * @param face         the face of the node to unregister, null for all faces.
     */
    void unregisterNodeAtPosition(BlockPos nodePosition, @Nullable Direction face);

    /**
     * Get all node containers at the given position.
     *
     * @param pos the position of the container.
     * @return the node containers at the given position, empty if there are none.
     */
    List<NodeContainer> getNodeContainersAtPosition(BlockPos pos);

    /**
     * Gets the node at the position on the given face.
     *
     * @param pos     the position of the node.
     * @param capFace the face the node is on.
     * @return the node at the position, null if nothing found.
     */
    @Nullable
    WorldNetworkNode getNode(BlockPos pos, @Nullable Direction capFace);

    boolean isNodePresent(BlockPos nodePosition);

    boolean isNodePresent(BlockPos nodePosition, @Nullable Direction facing);

    /**
     * @return a stream of all nodes in the network.
     */
    Stream<NodeContainer> nodeStream();

    /**
     * Get all nodes, only use this if you have to, streaming the nodes is preferred.
     *
     * @return all nodes in the network.
     */
    List<NodeContainer> getNodes();

    List<BlockPos> getNodePositions();

    /**
     * Register a traveller to the network.
     *
     * @param traveller the traveller to register.
     * @param send      if true send a message to clients about the registration.
     */
    void registerTraveller(WorldNetworkTraveller traveller, boolean send);

    /**
     * Remove a traveller from the network.
     *
     * @param traveller the traveller to unregister.
     * @param immediate determines if the traveller should be removed immediately, or at the end of the current tick.
     * @param send      if true send a message to clients about the removal.
     */
    void unregisterTraveller(WorldNetworkTraveller traveller, boolean immediate, boolean send);

    ServerLevel getLevel();

    /**
     * Merge this network with the given network.
     *
     * @param otherNetwork the network to merge with.
     * @return the resulting network from the merge.
     */
    IWorldNetwork merge(IWorldNetwork otherNetwork);

    /**
     * Transfer all network information to the given network.
     *
     * @param to the network to transfer all data to.
     */
    void transferNetworkData(IWorldNetwork to);

    /**
     * Check that all nodes are connected, splitting the network if they're not.
     */
    void validateNetwork();

    UUID getNetworkID();

    void update();

    CompoundTag save();
}