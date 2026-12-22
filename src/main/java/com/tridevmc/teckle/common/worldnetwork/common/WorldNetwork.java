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

package com.tridevmc.teckle.common.worldnetwork.common;

import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.api.capabilities.WorldNetworkTile;
import com.tridevmc.teckle.common.TeckleLog;
import com.tridevmc.teckle.common.network.messages.clientbound.TravellerDataMessage;
import com.tridevmc.teckle.common.network.messages.clientbound.TravellerMoveMessage;
import com.tridevmc.teckle.common.worldnetwork.common.node.NodeContainer;
import com.tridevmc.teckle.common.worldnetwork.common.node.PositionData;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nullable;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class WorldNetwork implements IWorldNetwork {

    private UUID id;
    private final ServerLevel level;

    protected HashMap<BlockPos, PositionData> networkNodes = new HashMap<>();
    protected Map<UUID, WorldNetworkTraveller> travellers = new LinkedHashMap<>();
    private final List<BlockPos> listenerNodePositions = new ArrayList<>();
    private final List<WorldNetworkTraveller> travellersToUnregister = new ArrayList<>();
    private Runnable loadTravellers = null;

    public WorldNetwork(ServerLevel level, @Nullable UUID id) {
        this.level = level;
        this.id = id == null ? UUID.randomUUID() : id;
        WorldNetworkDatabase.registerWorldNetwork(this);
    }

    private WorldNetwork(ServerLevel level) {
        this.level = level;
    }

    /**
     * Recreates a network saved by {@link #save()}, travellers are loaded on the first update.
     */
    static WorldNetwork load(ServerLevel level, CompoundTag compound) {
        WorldNetwork network = new WorldNetwork(level);
        network.id = compound.read("id", UUIDUtil.CODEC).orElseGet(UUID::randomUUID);
        WorldNetworkDatabase.registerWorldNetwork(network);
        network.loadNodes(compound.getListOrEmpty("nodes"));
        network.loadTravellersLater(compound.getListOrEmpty("travellers"));
        return network;
    }

    @Override
    public void registerNode(WorldNetworkNode node) {
        PositionData positionData = WorldNetworkDatabase.getNetworkDB(level).getPositionData(node.getPosition());
        positionData.add(this, node);
        networkNodes.putIfAbsent(node.getPosition(), positionData);
        node.setNetwork(this);
        checkListeners();

        listenerContainers().forEach(nodeContainer -> nodeContainer.getNetworkTile().onNodeAdded(node));

        if (node.hasNetworkTile() && node.getNetworkTile().listenToNetworkChange() && !listenerNodePositions.contains(node.getPosition())) {
            listenerNodePositions.add(node.getPosition());
        }
        TeckleLog.debug("Registered {} to network {}", node, this);
    }

    private List<NodeContainer> listenerContainers() {
        return listenerNodePositions.stream()
                .map(networkNodes::get)
                .filter(Objects::nonNull)
                .flatMap(pD -> pD.getNodeContainers(getNetworkID()).stream())
                .filter(WorldNetwork::isListener)
                .collect(Collectors.toList());
    }

    private static boolean isListener(NodeContainer container) {
        return container.getNode() != null
                && container.getNode().getNetworkTile() != null
                && container.getNode().getNetworkTile().listenToNetworkChange();
    }

    /**
     * Verifies that all listeners are still valid.
     */
    private void checkListeners() {
        listenerNodePositions.removeIf(pos -> !networkNodes.containsKey(pos)
                || networkNodes.get(pos).getNodeContainers(getNetworkID()).stream().noneMatch(WorldNetwork::isListener));
    }

    @Override
    public void unregisterNode(WorldNetworkNode node) {
        unregisterNodeAtPosition(node.getPosition(), node.getCapabilityFace());
    }

    @Override
    public void unregisterNodeAtPosition(BlockPos nodePosition, @Nullable Direction face) {
        TeckleLog.debug(this + "/Unregistering a node at, " + nodePosition);
        if (networkNodes.containsKey(nodePosition)) {
            PositionData positionData = networkNodes.get(nodePosition);
            List<NodeContainer> removedNodeContainers = positionData.getNodeContainers(this.getNetworkID()).stream()
                    .filter(nodeContainer -> faceMatches(face, nodeContainer.getFacing()) && nodeContainer.getPos().equals(nodePosition))
                    .collect(Collectors.toList());

            // Tell the removed node that everything else was removed.
            removedNodeContainers.stream().filter(WorldNetwork::isListener)
                    .forEach(removedContainer -> getNodes().forEach(nodeContainer -> {
                        if (!Objects.equals(removedContainer, nodeContainer))
                            removedContainer.getNetworkTile().onNodeRemoved(nodeContainer.getNode());
                    }));

            // Clean position data of any garbage data just in case.
            positionData.removeIf(getNetworkID(), nodeContainer -> faceMatches(face, nodeContainer.getFacing()) && nodeContainer.getPos().equals(nodePosition));

            // Notify listeners of the removed node.
            removedNodeContainers.forEach(removedContainer -> listenerContainers()
                    .forEach(nodeContainer -> nodeContainer.getNetworkTile().onNodeRemoved(removedContainer.getNode())));

            // Clean positiondata map of empty positions.
            networkNodes.values().removeIf(posData -> posData.getNodeContainers(getNetworkID()).isEmpty());
            checkListeners();
        }
        TeckleLog.debug(this + "/Unregistered node at, " + nodePosition);
    }

    /**
     * @param primary   the primary face to compare, returns true if this is null.
     * @param compareTo the secondary face to compare.
     * @return true if the faces match.
     */
    public boolean faceMatches(@Nullable Direction primary, @Nullable Direction compareTo) {
        return primary == null || primary == compareTo;
    }

    @Override
    public List<NodeContainer> getNodeContainersAtPosition(BlockPos pos) {
        if (!isNodePresent(pos))
            return Collections.emptyList();

        return networkNodes.get(pos).getNodeContainers(this.getNetworkID());
    }

    @Override
    @Nullable
    public WorldNetworkNode getNode(BlockPos pos, @Nullable Direction capFace) {
        Stream<NodeContainer> stream = getNodeContainersAtPosition(pos).stream();

        stream = stream.filter(nC -> nC.getFacing() == null || capFace == null || nC.getFacing() == capFace);

        if (capFace != null) {
            // Prefer the node that's on the requested face.
            stream = stream.sorted(Comparator.comparingInt(o -> o.getFacing() == capFace ? 0 : 1));
        }

        return stream.findFirst().map(NodeContainer::getNode).orElse(null);
    }

    @Override
    public boolean isNodePresent(BlockPos nodePosition) {
        return networkNodes.containsKey(nodePosition);
    }

    @Override
    public boolean isNodePresent(BlockPos nodePosition, @Nullable Direction facing) {
        return getNode(nodePosition, facing) != null;
    }

    @Override
    public Stream<NodeContainer> nodeStream() {
        return networkNodes.values().stream().flatMap(positionData -> positionData.getNodeContainers(getNetworkID()).stream());
    }

    @Override
    public List<NodeContainer> getNodes() {
        return nodeStream().collect(Collectors.toList());
    }

    @Override
    public List<BlockPos> getNodePositions() {
        return new ArrayList<>(networkNodes.keySet());
    }

    @Override
    public void registerTraveller(WorldNetworkTraveller traveller, boolean send) {
        traveller.network = this;
        travellers.put(traveller.getId(), traveller);
        if (send)
            new TravellerDataMessage(TravellerDataMessage.Action.REGISTER, traveller)
                    .sendToAllWatching(level, traveller.currentNode.getPosition());
    }

    @Override
    public void unregisterTraveller(WorldNetworkTraveller traveller, boolean immediate, boolean send) {
        if (!immediate) {
            travellersToUnregister.add(traveller);
        } else {
            travellers.remove(traveller.getId());

            if (traveller.currentNode != null) {
                getNodeContainersAtPosition(traveller.currentNode.getPosition())
                        .forEach(n -> n.getNode().unregisterTraveller(traveller));
            }
        }

        if (send && traveller.currentNode != null) {
            new TravellerDataMessage(TravellerDataMessage.Action.UNREGISTER, traveller)
                    .sendToAllWatching(level, traveller.currentNode.getPosition());
        }
    }

    @Override
    public ServerLevel getLevel() {
        return level;
    }

    @Override
    public WorldNetwork merge(IWorldNetwork otherNetwork) {
        int expectedSize = networkNodes.size() + otherNetwork.getNodes().size();
        TeckleLog.debug("Performing a merge of " + this + " and " + otherNetwork
                + "\n Expecting a node count of " + expectedSize);
        WorldNetwork mergedNetwork = new WorldNetwork(this.level, null);
        this.transferNetworkData(mergedNetwork);
        otherNetwork.transferNetworkData(mergedNetwork);

        mergedNetwork.listenerContainers().forEach(nodeContainer ->
                mergedNetwork.getNodes().stream().filter(streamedContainer -> streamedContainer != nodeContainer)
                        .forEach(streamedContainer -> nodeContainer.getNetworkTile().onNodeAdded(streamedContainer.getNode())));

        TeckleLog.debug("Completed merge, resulted in " + mergedNetwork);
        return mergedNetwork;
    }

    @Override
    public void transferNetworkData(IWorldNetwork to) {
        List<WorldNetworkTraveller> travellersToMove = new ArrayList<>(this.travellers.values());
        this.travellers.clear();

        List<NodeContainer> containersToMove = getNodes();

        for (NodeContainer container : containersToMove) {
            WorldNetworkNode node = container.getNode();
            remapNode(container, to);
            this.unregisterNode(node);
            to.registerNode(node);
        }

        for (WorldNetworkTraveller traveller : travellersToMove) {
            traveller.moveTo(to);
        }
    }

    /**
     * Nodes that are in unloaded chunks are saved against their old network id, remember where they went.
     */
    private void remapNode(NodeContainer container, IWorldNetwork to) {
        WorldNetworkDatabase networkDB = WorldNetworkDatabase.getNetworkDB(level);
        WorldNetworkDatabase.NodeKey key = new WorldNetworkDatabase.NodeKey(container.getPos(), container.getFacing());
        networkDB.getRemappedNodes().remove(key);

        if (!container.getNode().isLoaded()) {
            networkDB.getRemappedNodes().put(key, to.getNetworkID());
            TeckleLog.debug("Marking node as remapped " + container.getPos());
        } else {
            // Loaded nodes save their own network id, so their chunk needs saving.
            level.blockEntityChanged(container.getPos());
        }
    }

    @Override
    public void validateNetwork() {
        // Perform flood fill to validate all nodes are connected. Choose an arbitrary node to start from.
        TeckleLog.debug("Performing a network validation.");

        List<List<NodeContainer>> networks = new ArrayList<>();

        // Clean position data of any old stuff, just makes sure we don't try and iterate forever.
        networkNodes.values().removeIf(posData -> posData.getNodeContainers(getNetworkID()).isEmpty());
        HashMap<BlockPos, PositionData> uncheckedPositions = new HashMap<>(this.networkNodes);

        while (!uncheckedPositions.isEmpty()) {
            List<NodeContainer> newNetwork = fillFromPos(uncheckedPositions.keySet().iterator().next(), uncheckedPositions);
            for (NodeContainer checkedPosition : newNetwork) {
                uncheckedPositions.remove(checkedPosition.getPos());
            }
            networks.add(newNetwork);
        }

        // Only process a split if there's a new network that needs to be formed. RIP old network </3
        if (networks.size() > 1) {
            // Confirm all travellers that need to go are gone.
            removeUnregisteredTravellers();

            TeckleLog.debug("Splitting a network...");
            //Start from 1, leave 0 as this network.
            for (int networkNum = 1; networkNum < networks.size(); networkNum++) {
                List<NodeContainer> newNetworkData = networks.get(networkNum);
                WorldNetwork newNetwork = new WorldNetwork(this.level, null);
                for (NodeContainer nodeContainer : newNetworkData) {
                    remapNode(nodeContainer, newNetwork);
                    this.unregisterNode(nodeContainer.getNode());
                    newNetwork.registerNode(nodeContainer.getNode());
                }
                List<WorldNetworkTraveller> matchingTravellers = travellers.values().stream()
                        .filter(traveller -> newNetwork.isNodePresent(traveller.currentNode.getPosition()))
                        .collect(Collectors.toList());
                for (WorldNetworkTraveller matchingTraveller : matchingTravellers) {
                    matchingTraveller.moveTo(newNetwork);
                }
            }
        }

        TeckleLog.debug("Finished validation, resulted in {} networks.", networks.size());
    }

    @Override
    public UUID getNetworkID() {
        return this.id;
    }

    private List<NodeContainer> fillFromPos(BlockPos startAt, HashMap<BlockPos, PositionData> remainingPositions) {
        Deque<BlockPos> posStack = new ArrayDeque<>();
        Set<BlockPos> iteratedPositions = new HashSet<>();
        List<NodeContainer> out = new ArrayList<>();

        posStack.add(startAt);
        iteratedPositions.add(startAt);

        while (!posStack.isEmpty()) {
            BlockPos pos = posStack.remove();
            out.addAll(remainingPositions.get(pos).getNodeContainers(getNetworkID()));

            for (Direction direction : Direction.values()) {
                BlockPos offsetPos = pos.relative(direction);

                if (!iteratedPositions.contains(offsetPos)) {
                    boolean addToStack = remainingPositions.containsKey(offsetPos)
                            && remainingPositions.get(offsetPos).getNodeContainers(getNetworkID()).stream()
                            .anyMatch(nC -> nC.getNode().canConnectTo(direction.getOpposite()));
                    if (addToStack) {
                        posStack.add(offsetPos);
                    }
                }
                iteratedPositions.add(offsetPos);
            }
        }

        return out;
    }

    @Override
    public void update() {
        if (loadTravellers != null) {
            loadTravellers.run();
            loadTravellers = null;
        }

        // Updating travellers can add and remove travellers, so work from a copy.
        List.copyOf(travellers.values()).forEach(WorldNetworkTraveller::update);

        removeUnregisteredTravellers();
    }

    private void removeUnregisteredTravellers() {
        for (WorldNetworkTraveller traveller : travellersToUnregister) {
            if (traveller == null)
                continue;
            if (traveller.currentNode != WorldNetworkNode.NONE && isNodePresent(traveller.currentNode.getPosition())) {
                WorldNetworkNode node = getNode(traveller.currentNode.getPosition(), traveller.currentNode.getCapabilityFace());
                if (node != null)
                    node.unregisterTraveller(traveller);
            }
            travellers.remove(traveller.getId());
        }
        travellersToUnregister.clear();
    }

    @Override
    public String toString() {
        return "WorldNetwork{" +
                "nodeCount=" + networkNodes.size() +
                ", travellerCount=" + travellers.size() +
                ", level=" + level.dimension().identifier() +
                '}';
    }

    @Override
    public CompoundTag save() {
        CompoundTag compound = new CompoundTag();
        compound.store("id", UUIDUtil.CODEC, id);

        // Serialize nodes first.
        ListTag nodes = new ListTag();
        for (NodeContainer container : getNodes()) {
            CompoundTag node = new CompoundTag();
            node.store("pos", BlockPos.CODEC, container.getPos());
            if (container.getFacing() != null)
                node.store("face", Direction.CODEC, container.getFacing());
            if (container.getNetworkTile() != null) {
                node.put("tile", container.getNetworkTile().serializeData());
            } else {
                node.put("node", container.getNode().save());
            }
            nodes.add(node);
        }
        compound.put("nodes", nodes);

        // Travellers that haven't been loaded yet are saved as they were.
        ListTag travellerList = new ListTag();
        if (loadTravellers != null) {
            travellerList.addAll(unloadedTravellers);
        }
        travellers.values().forEach(traveller -> travellerList.add(traveller.save()));
        compound.put("travellers", travellerList);
        return compound;
    }

    private void loadNodes(ListTag nodes) {
        int deserialized = 0;
        for (int i = 0; i < nodes.size(); i++) {
            CompoundTag nodeData = nodes.getCompoundOrEmpty(i);
            BlockPos pos = nodeData.read("pos", BlockPos.CODEC).orElse(BlockPos.ZERO);
            Direction face = nodeData.read("face", Direction.CODEC).orElse(null);
            WorldNetworkNode node = null;

            if (nodeData.contains("tile")) {
                WorldNetworkTile networkTile = WorldNetworkTile.create(this, pos, face, nodeData.getCompoundOrEmpty("tile"));
                if (networkTile == null)
                    continue;

                node = networkTile.createNode(this, pos);
                node.setNetworkTile(networkTile);
                networkTile.setNode(node);
            } else if (nodeData.contains("node")) {
                node = WorldNetworkNode.create(this, pos, face, nodeData.getCompoundOrEmpty("node"));
            }

            if (node != null) {
                registerNode(node);
                deserialized++;
            }
        }

        TeckleLog.debug("Deserialized {} nodes, expected: {}", deserialized, nodes.size());
    }

    private ListTag unloadedTravellers = new ListTag();

    private void loadTravellersLater(ListTag travellerList) {
        unloadedTravellers = travellerList;
        loadTravellers = () -> {
            int failures = 0;
            for (int i = 0; i < travellerList.size(); i++) {
                CompoundTag travellerData = travellerList.getCompoundOrEmpty(i);
                try {
                    WorldNetworkTraveller traveller = new WorldNetworkTraveller(new CompoundTag());
                    traveller.network = WorldNetwork.this;
                    traveller.load(travellerData);
                    traveller.genPath(true);
                    registerTraveller(traveller, true);
                } catch (RuntimeException e) {
                    failures++;
                    TeckleLog.error("Failed to load traveller " + travellerData, e);
                }
            }
            unloadedTravellers = new ListTag();
            TeckleLog.debug("Failed to load {} out of {} travellers.", failures, travellerList.size());
        };
    }
}