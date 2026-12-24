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

import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.api.capabilities.impl.WorldNetworkAssistantHolder;
import com.tridevmc.teckle.client.worldnetwork.DummyNetworkTraveller;
import com.tridevmc.teckle.common.TeckleLog;
import com.tridevmc.teckle.common.worldnetwork.common.NetworkTileRegistry;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Used to store node data on tiles.
 */
public abstract class WorldNetworkTile {
    protected Direction capabilityFace;
    private Level level;
    private WorldNetworkNode node;
    private BlockPos pos;
    private final Map<UUID, DummyNetworkTraveller> dummyTravellers = new HashMap<>();

    /**
     * WorldNetworkTile default constructor, you need to have a constructor with a level, position, and direction to properly load.
     *
     * @param level the world the tile resides in.
     * @param pos   the position of the tile.
     * @param face  the face of the tile.
     */
    public WorldNetworkTile(Level level, BlockPos pos, @Nullable Direction face) {
        this.level = level;
        this.pos = pos;
        this.capabilityFace = face;
        TeckleLog.debug("Created a network tile, {} {} {}", level, pos, face);
    }

    /**
     * Create a network tile from saved data.
     */
    @Nullable
    public static WorldNetworkTile create(IWorldNetwork network, BlockPos pos, @Nullable Direction face, CompoundTag serializedData) {
        Identifier id = Identifier.parse(serializedData.getStringOr("id", ""));
        WorldNetworkTile createdTile = NetworkTileRegistry.createNetworkTile(id, network.getLevel(), pos, face);
        if (createdTile != null)
            createdTile.load(serializedData.getCompoundOrEmpty("ImplementationData"));

        return createdTile;
    }

    public Level getLevel() {
        return level;
    }

    public void setLevel(Level level) {
        this.level = level;
    }

    public BlockPos getPos() {
        return pos;
    }

    public void setPos(BlockPos pos) {
        this.pos = pos;
    }

    /**
     * Add client traveller, used for rendering.
     *
     * @param traveller
     */
    public void addClientTraveller(DummyNetworkTraveller traveller) {
        dummyTravellers.put(WorldNetworkTraveller.getId(traveller.data), traveller);
    }

    /**
     * Remove client traveller by data, used for rendering.
     *
     * @param data
     */
    public void removeClientTraveller(CompoundTag data) {
        dummyTravellers.remove(WorldNetworkTraveller.getId(data));
    }

    /**
     * Get a map of all the client travellers on this tile.
     *
     * @return a map of travellers.
     */
    public Map<UUID, DummyNetworkTraveller> getClientTravellers() {
        return dummyTravellers;
    }

    /**
     * Called after a network has been loaded from SavedData, allows adding of missing nodes for endpoints and such.
     *
     * @param network
     */
    public void networkReloaded(IWorldNetwork network) {
    }

    /**
     * Check if this tile can be added to a given network with a neighbour on a specified side.
     *
     * @param network the network to add to
     * @param side    the direction of the neighbour that wants to add
     * @return true if can be added false otherwise.
     */
    public boolean isValidNetworkMember(IWorldNetwork network, @Nullable Direction side) {
        return side == getOutputFace();
    }

    /**
     * Get the current node stored in this object.
     *
     * @return
     */
    public WorldNetworkNode getNode() {
        return this.node;
    }

    /**
     * Set the stored node of this tile.
     *
     * @param node the node to set to.
     */
    public void setNode(WorldNetworkNode node) {
        this.node = node;
    }

    /**
     * Create a new node for the given network, should ALWAYS be a new instance.
     *
     * @param network the network to create the node for.
     * @return a new node.
     */
    public abstract WorldNetworkNode createNode(IWorldNetwork network, BlockPos pos);

    /**
     * Check if the tile can accept a given traveller, DO NOT forward to your node.
     * This is secondary validation for things that you store in your tile
     *
     * @param traveller the traveller to check.
     * @param from      the direction the traveller is coming from
     * @return true if accepted, false otherwise.
     */
    public abstract boolean canAcceptTraveller(WorldNetworkTraveller traveller, Direction from);

    /**
     * Can this node be connected to from the given side?
     *
     * @param side the side to connect to.
     * @return true if connections are possible, false otherwise.
     */
    public abstract boolean canConnectTo(Direction side);

    /**
     * Handles a traveller being returned to this tile after all destinations have been attempted.
     * Only relevant if this node is an entrypoint.
     *
     * @param traveller
     * @param side
     */
    public void acceptReturn(WorldNetworkTraveller traveller, Direction side) {
    }

    /**
     * Determines if the network tile will be notified of nodes being added and removed from the network.
     *
     * @return true to listen for changes, false if no changes are received.
     */
    public boolean listenToNetworkChange() {
        return false;
    }

    /**
     * Called when a node is added from the worldnetwork, only called if listenToNetworkChange is true.
     *
     * @param addedNode the node that was added.
     */
    public void onNodeAdded(WorldNetworkNode addedNode) {
    }

    /**
     * Called when a node is removed from the worldnetwork, only called if listenToNetworkChange is true.
     *
     * @param removedNode the node that was removed.
     */
    public void onNodeRemoved(WorldNetworkNode removedNode) {
    }

    /**
     * The output face of the tile, only applies to tiles that add things to networks.
     *
     * @return the output face of the tile, null if this doesn't output.
     */
    @Nullable
    public Direction getOutputFace() {
        return null;
    }

    /**
     * Get the face that this tile is associated with, should be equal to the face used in getCapability calls.
     *
     * @return the face used to get this tile from a capability
     */
    @Nullable
    public Direction getCapabilityFace() {
        return capabilityFace;
    }

    /**
     * Set the capability face this tile is associated with, only used during instantiation.
     *
     * @param capabilityFace the new capability face.
     */
    public void setCapabilityFace(@Nullable Direction capabilityFace) {
        this.capabilityFace = capabilityFace;
    }

    @Nullable
    public BlockEntity getBlockEntity() {
        return getLevel().getBlockEntity(getNode().getPosition());
    }

    @Nullable
    public <T> IWorldNetworkAssistant<T> getNetworkAssistant(Class<T> type) {
        return WorldNetworkAssistantHolder.INSTANCE.getAssistant(type);
    }

    public CompoundTag serializeData() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", NetworkTileRegistry.getNetworkTileName(this.getClass()).toString());
        tag.put("ImplementationData", save());
        return tag;
    }

    protected abstract CompoundTag save();

    protected abstract void load(CompoundTag tag);
}