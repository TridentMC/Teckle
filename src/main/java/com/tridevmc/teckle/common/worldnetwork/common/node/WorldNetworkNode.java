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

package com.tridevmc.teckle.common.worldnetwork.common.node;

import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.api.capabilities.CapabilityWorldNetworkTile;
import com.tridevmc.teckle.api.capabilities.WorldNetworkTile;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkDatabase;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.UUID;

/**
 * A node in a worldnetwork, contains the position and the current travellers.
 */
public class WorldNetworkNode {

    // Empty node, used instead of null because fuck NPEs.
    public static final WorldNetworkNode NONE = new WorldNetworkNode();
    public WorldNetworkTile tile = null;
    private BlockPos position;
    private Direction capabilityFace = null;
    private IWorldNetwork network;
    private final HashMap<UUID, WorldNetworkTraveller> travellers = new HashMap<>();
    private final WorldNetworkNode[] neighbours = new WorldNetworkNode[6];

    public WorldNetworkNode() {
        this.setPosition(new BlockPos(0, -2048, 0));
        this.setNetwork(null);
    }

    public WorldNetworkNode(IWorldNetwork network, BlockPos position, @Nullable Direction capabilityFace) {
        this.setNetwork(network);
        this.setPosition(position);
        this.setCapabilityFace(capabilityFace);
    }

    @Nullable
    public static WorldNetworkNode create(IWorldNetwork network, BlockPos pos, @Nullable Direction face, CompoundTag serializedData) {
        Identifier id = Identifier.parse(serializedData.getStringOr("id", ""));
        WorldNetworkNode createdNode = NetworkNodeRegistry.createNetworkNode(id, network, pos, face);
        if (createdNode != null)
            createdNode.load(serializedData);

        return createdNode;
    }

    @Nullable
    public WorldNetworkNode getNeighbour(Direction direction) {
        WorldNetworkNode neighbour = neighbours[direction.ordinal()];
        if (neighbour == null) {
            neighbour = network.getNode(position.relative(direction), direction.getOpposite());
            if (neighbour == null)
                neighbour = NONE;
            neighbours[direction.ordinal()] = neighbour;
        }
        return neighbour == NONE ? null : neighbour;
    }

    public void forgetNeighbours() {
        Arrays.fill(neighbours, null);
    }

    public boolean isLoaded() {
        return getNetwork() != null && getNetwork().getLevel() != null
                && getNetwork().getLevel().isLoaded(getPosition());
    }

    public boolean canAcceptTraveller(WorldNetworkTraveller traveller, Direction from) {
        return getNetworkTile() == null || getNetworkTile().canAcceptTraveller(traveller, from);
    }

    /**
     * Forward method for network tiles, returns true if no network tile is associated with this.
     * <p>
     * Used to determine if this node can be connected to from the given side.
     */
    public boolean canConnectTo(Direction side) {
        return getNetworkTile() == null || getNetworkTile().canConnectTo(side);
    }

    @Nullable
    public WorldNetworkTile getNetworkTile() {
        if (tile == null && isLoaded()) {
            tile = CapabilityWorldNetworkTile.getNetworkTileAtPosition(getNetwork().getLevel(), getPosition(), getCapabilityFace());
        }

        return tile;
    }

    public void setNetworkTile(WorldNetworkTile tile) {
        this.tile = tile;
    }

    public boolean hasNetworkTile() {
        return isLoaded() && getNetworkTile() != null;
    }

    public void registerTraveller(WorldNetworkTraveller traveller) {
        travellers.put(traveller.getId(), traveller);
        markChanged();
    }

    public void unregisterTraveller(WorldNetworkTraveller traveller) {
        travellers.remove(traveller.getId());
        markChanged();
    }

    private void markChanged() {
        if (network != null)
            WorldNetworkDatabase.getNetworkDB(network.getLevel()).markChanged(position);
    }

    @Nullable
    public Direction getCapabilityFace() {
        return capabilityFace;
    }

    public void setCapabilityFace(@Nullable Direction capabilityFace) {
        this.capabilityFace = capabilityFace;
    }

    public boolean isEndpoint() {
        return this instanceof WorldNetworkEndpoint;
    }

    public boolean isEntrypoint() {
        return this instanceof WorldNetworkEntryPoint;
    }

    /**
     * Check if travellers can start or end their path here.
     */
    public boolean isTerminal() {
        return isEndpoint() || isEntrypoint();
    }

    public Collection<WorldNetworkTraveller> getTravellers() {
        return (travellers.values());
    }

    @Override
    public String toString() {
        return "WorldNetworkNode{" +
                "position=" + getPosition() +
                ", capabilityFace=" + getCapabilityFace() +
                '}';
    }

    public IWorldNetwork getNetwork() {
        return network;
    }

    public void setNetwork(IWorldNetwork network) {
        this.network = network;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", NetworkNodeRegistry.getNetworkNodeName(this.getClass()).toString());
        return tag;
    }

    public void load(CompoundTag tag) {
        // NOOP
    }

    public BlockPos getPosition() {
        return position;
    }

    public void setPosition(BlockPos position) {
        this.position = position;
    }
}