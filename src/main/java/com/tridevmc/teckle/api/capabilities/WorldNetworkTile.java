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

public abstract class WorldNetworkTile {
    protected Direction capabilityFace;
    private Level level;
    private WorldNetworkNode node;
    private BlockPos pos;
    private final Map<UUID, DummyNetworkTraveller> dummyTravellers = new HashMap<>();

    public WorldNetworkTile(Level level, BlockPos pos, @Nullable Direction face) {
        this.level = level;
        this.pos = pos;
        this.capabilityFace = face;
        TeckleLog.debug("Created a network tile, {} {} {}", level, pos, face);
    }

    /**
     * Recreates a network tile from data saved by {@link #serializeData}.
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

    public void addClientTraveller(DummyNetworkTraveller traveller) {
        dummyTravellers.put(WorldNetworkTraveller.getId(traveller.data), traveller);
    }

    public void removeClientTraveller(CompoundTag data) {
        dummyTravellers.remove(WorldNetworkTraveller.getId(data));
    }

    public Map<UUID, DummyNetworkTraveller> getClientTravellers() {
        return dummyTravellers;
    }

    public void networkReloaded(IWorldNetwork network) {
    }

    public boolean isValidNetworkMember(IWorldNetwork network, @Nullable Direction side) {
        return side == getOutputFace();
    }

    public WorldNetworkNode getNode() {
        return this.node;
    }

    public void setNode(WorldNetworkNode node) {
        this.node = node;
    }

    public abstract WorldNetworkNode createNode(IWorldNetwork network, BlockPos pos);

    public abstract boolean canAcceptTraveller(WorldNetworkTraveller traveller, Direction from);

    public abstract boolean canConnectTo(Direction side);

    public void acceptReturn(WorldNetworkTraveller traveller, Direction side) {
    }

    public boolean listenToNetworkChange() {
        return false;
    }

    public void onNodeAdded(WorldNetworkNode addedNode) {
    }

    public void onNodeRemoved(WorldNetworkNode removedNode) {
    }

    @Nullable
    public Direction getOutputFace() {
        return null;
    }

    @Nullable
    public Direction getCapabilityFace() {
        return capabilityFace;
    }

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