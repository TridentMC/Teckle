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

package com.tridevmc.teckle.api.capabilities.impl;

import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.api.capabilities.CapabilityWorldNetworkTile;
import com.tridevmc.teckle.api.capabilities.IWorldNetworkAssistant;
import com.tridevmc.teckle.api.capabilities.WorldNetworkTile;
import com.tridevmc.teckle.common.TeckleLog;
import com.tridevmc.teckle.common.helper.ItemHandlers;
import com.tridevmc.teckle.common.worldnetwork.common.DropActions;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetwork;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkEntryPoint;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkNode;
import com.tridevmc.teckle.common.worldnetwork.item.ItemNetworkEndpoint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;

/**
 * The network assistant for the teckle item worldnetwork.
 */
public class ItemNetworkAssistant implements IWorldNetworkAssistant<ItemStack> {

    /**
     * Check if the block has any potential connections to tubes around it.
     *
     * @param pos the position of the tube to check around
     * @return a list of neighbouring networks.
     */
    public static List<IWorldNetwork> getNeighbourNetworks(WorldNetworkTile networkTile, Level level, BlockPos pos) {
        List<IWorldNetwork> neighbourNetworks = new ArrayList<>();

        for (Direction facing : Direction.values()) {
            if (!networkTile.canConnectTo(facing))
                continue;

            WorldNetworkTile neighbourNetworkTile = CapabilityWorldNetworkTile.getNetworkTileAtPosition(level, pos.relative(facing), facing.getOpposite());
            if (neighbourNetworkTile == null || neighbourNetworkTile.getNode() == null || neighbourNetworkTile.getNode().getNetwork() == null)
                continue;

            if (!neighbourNetworks.contains(neighbourNetworkTile.getNode().getNetwork()))
                neighbourNetworks.add(neighbourNetworkTile.getNode().getNetwork());
        }

        return neighbourNetworks;
    }

    /**
     * Get a list of potential tiles to connect to.
     *
     * @return a list of tiles with an item handler or network tile.
     */
    public static List<BlockPos> getPotentialNeighbourNodes(WorldNetworkTile networkTile, boolean loadChunks) {
        List<BlockPos> neighbourNodes = new ArrayList<>();
        BlockPos pos = networkTile.getPos();
        Level level = networkTile.getLevel();

        for (Direction facing : Direction.values()) {
            BlockPos neighbourPos = pos.relative(facing);
            if (!loadChunks && !level.isLoaded(neighbourPos))
                continue;

            if (level.getBlockEntity(neighbourPos) != null && networkTile.canConnectTo(facing)) {
                if (CapabilityWorldNetworkTile.isPositionNetworkTile(level, neighbourPos, facing.getOpposite())
                        || ItemHandlers.isItemHandler(level, neighbourPos, facing.getOpposite())) {
                    neighbourNodes.add(neighbourPos);
                }
            }
        }

        return neighbourNodes;
    }

    @Override
    public void onNodePlaced(ServerLevel level, BlockPos pos) {
        try {
            List<WorldNetworkTile> handledTiles = new ArrayList<>();
            for (Direction facing : Direction.values()) {
                WorldNetworkTile thisNetworkTile = CapabilityWorldNetworkTile.getNetworkTileAtPosition(level, pos, facing);
                if (thisNetworkTile == null || handledTiles.contains(thisNetworkTile))
                    continue;

                handledTiles.add(thisNetworkTile);
                if (thisNetworkTile.getNode() != null)
                    continue;

                List<IWorldNetwork> neighbourNetworks = getNeighbourNetworks(thisNetworkTile, level, pos);
                if (!neighbourNetworks.isEmpty()) {
                    // Found neighbour networks, join the network or merge.
                    IWorldNetwork network = neighbourNetworks.remove(0);
                    thisNetworkTile.setNode(thisNetworkTile.createNode(network, pos));
                    network.registerNode(thisNetworkTile.getNode());

                    while (!neighbourNetworks.isEmpty()) {
                        network = network.merge(neighbourNetworks.remove(0));
                    }
                } else {
                    // No neighbours, make a new network.
                    WorldNetwork network = new WorldNetwork(level, null);
                    WorldNetworkNode node = thisNetworkTile.createNode(network, pos);
                    thisNetworkTile.setNode(node);
                    network.registerNode(node);
                }

                //Check for possible neighbour nodes...
                for (BlockPos neighbourPos : getPotentialNeighbourNodes(thisNetworkTile, false)) {
                    BlockPos posDiff = pos.subtract(neighbourPos);
                    Direction capabilityFace = WorldNetworkTraveller.getFacingFromVector(posDiff);
                    IWorldNetwork network = thisNetworkTile.getNode().getNetwork();

                    WorldNetworkTile neighbourNetworkTile = CapabilityWorldNetworkTile.getNetworkTileAtPosition(level, neighbourPos, capabilityFace);
                    if (neighbourNetworkTile != null) {
                        if (!network.isNodePresent(neighbourPos)) {
                            network.registerNode(neighbourNetworkTile.createNode(network, neighbourPos));
                            neighbourNetworkTile.setNode(network.getNode(neighbourPos, capabilityFace));
                        }
                    } else if (!network.isNodePresent(neighbourPos, capabilityFace)) {
                        network.registerNode(new ItemNetworkEndpoint(network, neighbourPos, capabilityFace));
                    }
                }

                if (thisNetworkTile.getCapabilityFace() == null)
                    break;
            }
        } catch (RuntimeException e) {
            TeckleLog.error("Failed to add a node at " + pos + " to the network.", e);
        }
    }

    @Override
    public void onNodeNeighbourChange(ServerLevel level, BlockPos pos, BlockPos neighbour) {
        try {
            Direction face = WorldNetworkTraveller.getFacingFromVector(pos.subtract(neighbour));
            WorldNetworkTile thisNetworkTile = CapabilityWorldNetworkTile.getNetworkTileAtPosition(level, pos, face.getOpposite());
            if (thisNetworkTile == null)
                return;

            if (thisNetworkTile.getNode() == null) {
                onNodePlaced(level, pos);
                return;
            }

            IWorldNetwork network = thisNetworkTile.getNode().getNetwork();
            if (network == null)
                return;

            if (!network.isNodePresent(neighbour)) {
                // Node not already present, check if we can add to network.
                addNode(level, neighbour, face, thisNetworkTile);
            } else {
                // A node is present, check if it's still valid in this network.
                checkNeighbourValidity(level, neighbour, face, thisNetworkTile);
            }
        } catch (RuntimeException e) {
            TeckleLog.error("Failed to handle a neighbour change at " + pos + ".", e);
        }
    }

    private void checkNeighbourValidity(Level level, BlockPos neighbour, Direction face, WorldNetworkTile networkTile) {
        if (level.getBlockEntity(neighbour) == null) {
            networkTile.getNode().getNetwork().unregisterNodeAtPosition(neighbour, face);
        } else if (!ItemHandlers.isItemHandler(level, neighbour, face)) {
            WorldNetworkTile neighbourNetworkTile = CapabilityWorldNetworkTile.getNetworkTileAtPosition(level, neighbour, face);
            if (neighbourNetworkTile != null && neighbourNetworkTile.isValidNetworkMember(networkTile.getNode().getNetwork(), face))
                return;

            networkTile.getNode().getNetwork().unregisterNodeAtPosition(neighbour, face);
        }
    }

    private void addNode(Level level, BlockPos neighbourPos, Direction face, WorldNetworkTile networkTile) {
        IWorldNetwork network = networkTile.getNode().getNetwork();
        if (level.getBlockEntity(neighbourPos) == null)
            return;

        if (ItemHandlers.isItemHandler(level, neighbourPos, face)) {
            // Create endpoint and put it in the network.
            network.registerNode(new ItemNetworkEndpoint(network, neighbourPos, face));
        } else {
            // Create node from network tile and put it in the network.
            WorldNetworkTile neighbourNetworkTile = CapabilityWorldNetworkTile.getNetworkTileAtPosition(level, neighbourPos, face);
            if (neighbourNetworkTile == null || !neighbourNetworkTile.isValidNetworkMember(network, face))
                return;

            if (neighbourNetworkTile.getNode() != null && neighbourNetworkTile.getNode().getNetwork() != null) {
                network.merge(neighbourNetworkTile.getNode().getNetwork());
            } else {
                WorldNetworkNode neighbourNode = neighbourNetworkTile.createNode(network, neighbourPos);
                neighbourNetworkTile.setNode(neighbourNode);
                network.registerNode(neighbourNode);
            }
        }
    }

    @Override
    public void onNodeBroken(ServerLevel level, BlockPos pos) {
        try {
            // The block is already gone at this point, use the state from the tile instead.
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity == null)
                return;

            // Check all faces including null to ensure that all nodes are removed properly.
            for (int i = -1; i < Direction.values().length; i++) {
                Direction facing = i > -1 ? Direction.values()[i] : null;
                WorldNetworkTile thisNetworkTile = level.getCapability(CapabilityWorldNetworkTile.NETWORK_TILE_CAPABILITY,
                        pos, blockEntity.getBlockState(), blockEntity, facing);
                if (thisNetworkTile != null && thisNetworkTile.getNode() != null && !(i > -1 && thisNetworkTile.getCapabilityFace() == null)) {
                    IWorldNetwork network = thisNetworkTile.getNode().getNetwork();
                    TeckleLog.debug("Found networktile on {} it is being removed.", network);
                    network.unregisterNodeAtPosition(pos, facing);
                    network.validateNetwork();
                    thisNetworkTile.setNode(null);
                }
            }
        } catch (RuntimeException e) {
            TeckleLog.error("Failed to remove the node at " + pos + " from the network.", e);
        }
    }

    @Override
    public ItemStack insertData(@Nullable WorldNetworkEntryPoint entryPoint, BlockPos insertInto, ItemStack insertData,
                                Map<String, Tag> additionalData,
                                BiPredicate<WorldNetworkNode, Direction> endpointPredicate,
                                boolean networksInsertionOnly, boolean simulate) {
        if (entryPoint == null || insertData.isEmpty())
            return insertData.copy();

        ItemStack remaining = insertData.copy();
        IWorldNetwork network = entryPoint.getNetwork();
        Direction insertFace = entryPoint.getOutputFace().getOpposite();

        if (network == null)
            return remaining;

        if (network.isNodePresent(insertInto, insertFace)) {
            CompoundTag data = new CompoundTag();
            WorldNetworkTraveller.setStack(data, insertData, network.getLevel().registryAccess());
            additionalData.forEach(data::put);
            WorldNetworkTraveller traveller = entryPoint.addTraveller(data, !simulate, endpointPredicate);

            if (traveller == WorldNetworkTraveller.NONE) {
                if (networksInsertionOnly)
                    return remaining;
            } else {
                if (simulate)
                    network.unregisterTraveller(traveller, true, false);
                traveller.dropActions.put(DropActions.ITEMSTACK_ID, DropActions.ITEMSTACK);
                remaining = ItemStack.EMPTY;
            }
        }

        if (!remaining.isEmpty() && !networksInsertionOnly) {
            ResourceHandler<ItemResource> insertionHandler = ItemHandlers.get(network.getLevel(), insertInto, insertFace);
            if (insertionHandler != null) {
                remaining = ItemHandlers.insert(insertionHandler, remaining, simulate);
            }
        }

        return remaining;
    }
}