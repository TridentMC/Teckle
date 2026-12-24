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
import java.util.Collection;
import java.util.Queue;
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
     * Load a saved network, travellers get loaded on the first update.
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
        forgetNeighbours(node.getPosition());
        checkListeners();
        markChanged(node.getPosition());

        listenerContainers().forEach(nodeContainer -> nodeContainer.getNetworkTile().onNodeAdded(node));

        if (node.hasNetworkTile() && node.getNetworkTile().listenToNetworkChange() && !listenerNodePositions.contains(node.getPosition())) {
            listenerNodePositions.add(node.getPosition());
        }
        TeckleLog.debug("Registered {} to network {}", node, this);
    }

    private void forgetNeighbours(BlockPos pos) {
        getNodeContainersAtPosition(pos).forEach(container -> container.getNode().forgetNeighbours());
        for (Direction direction : Direction.values())
            getNodeContainersAtPosition(pos.relative(direction)).forEach(container -> container.getNode().forgetNeighbours());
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
     * Validates all of the node positions marked as a listener are valid.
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
        TeckleLog.debug("{}/Unregistering a node at, {}", this, nodePosition);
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

            removedNodeContainers.forEach(removedContainer -> removedContainer.getNode().forgetNeighbours());
            forgetNeighbours(nodePosition);

            if (positionData.getNodeContainers(getNetworkID()).isEmpty())
                networkNodes.remove(nodePosition);
            checkListeners();
            markChanged(nodePosition);
        }
        TeckleLog.debug("{}/Unregistered node at, {}", this, nodePosition);
    }

    /**
     * Compares a face with another, used for unregistering nodes, will default to true if primary is null.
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
        WorldNetworkNode faceless = null;
        for (NodeContainer container : getNodeContainersAtPosition(pos)) {
            if (capFace == null || container.getFacing() == capFace)
                return container.getNode();
            if (container.getFacing() == null && faceless == null)
                faceless = container.getNode();
        }
        return faceless;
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
        markChanged(traveller.getSource());
        if (send)
            new TravellerDataMessage(TravellerDataMessage.Action.REGISTER, traveller, true)
                    .sendToAllWatching(level, traveller.currentNode.getPosition());
    }

    @Override
    public void unregisterTraveller(WorldNetworkTraveller traveller, boolean immediate, boolean send) {
        if (!immediate) {
            travellersToUnregister.add(traveller);
        } else {
            travellers.remove(traveller.getId());
            markChanged(traveller.nextNode.getPosition());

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
    public IWorldNetwork merge(IWorldNetwork otherNetwork) {
        if (otherNetwork == this)
            return this;

        boolean otherIsLarger = otherNetwork.getNodePositions().size() > networkNodes.size();
        IWorldNetwork larger = otherIsLarger ? otherNetwork : this;
        IWorldNetwork smaller = otherIsLarger ? this : otherNetwork;

        TeckleLog.debug("Merging {} into {}", smaller, larger);
        smaller.transferNetworkData(larger);
        return larger;
    }

    @Override
    public void transferNetworkData(IWorldNetwork to) {
        List<WorldNetworkTraveller> travellersToMove = new ArrayList<>(this.travellers.values());
        this.travellers.clear();

        List<NodeContainer> containersToMove = getNodes();

        for (NodeContainer container : containersToMove) {
            WorldNetworkNode node = container.getNode();
            this.unregisterNode(node);
            to.registerNode(node);
        }

        for (WorldNetworkTraveller traveller : travellersToMove) {
            traveller.moveTo(to);
        }
    }

    @Override
    public void validateNetwork(BlockPos removedPos) {
        // Search out from every neighbour, the ones that are still connected will meet.
        var searches = new ArrayDeque<NetworkSearch>();
        for (var direction : Direction.values()) {
            var neighbourPos = removedPos.relative(direction);
            if (isNodePresent(neighbourPos))
                searches.add(new NetworkSearch(neighbourPos));
        }

        // Take turns, the last one left keeps this network so we never have to search all of it.
        while (searches.size() > 1) {
            var search = searches.remove();
            if (search.remaining.isEmpty()) {
                split(search.found);
            } else {
                searches.add(searchNext(search, searches));
            }
        }
    }

    /**
     * Search around the next position, joins any other search that it runs into.
     */
    private NetworkSearch searchNext(NetworkSearch search, Collection<NetworkSearch> others) {
        var pos = search.remaining.remove();
        for (var direction : Direction.values()) {
            var neighbourPos = pos.relative(direction);
            if (search.found.contains(neighbourPos) || !isConnected(pos, direction))
                continue;

            var met = others.stream().filter(other -> other.found.contains(neighbourPos)).findFirst();
            if (met.isPresent()) {
                others.remove(met.get());
                search = search.merge(met.get());
            } else {
                search.add(neighbourPos);
            }
        }
        return search;
    }

    private boolean isConnected(BlockPos pos, Direction direction) {
        return getNodeContainersAtPosition(pos).stream().anyMatch(nC -> nC.getNode().canConnectTo(direction))
                && getNodeContainersAtPosition(pos.relative(direction)).stream().anyMatch(nC -> nC.getNode().canConnectTo(direction.getOpposite()));
    }

    /**
     * Move the given positions to a new network. RIP old network </3
     */
    private void split(Set<BlockPos> positions) {
        // Confirm all travellers that need to go are gone.
        removeUnregisteredTravellers();

        TeckleLog.debug("Splitting a network...");
        WorldNetwork newNetwork = new WorldNetwork(this.level, null);
        for (BlockPos pos : positions) {
            for (NodeContainer nodeContainer : List.copyOf(getNodeContainersAtPosition(pos))) {
                this.unregisterNode(nodeContainer.getNode());
                newNetwork.registerNode(nodeContainer.getNode());
            }
        }
        List<WorldNetworkTraveller> matchingTravellers = travellers.values().stream()
                .filter(traveller -> newNetwork.isNodePresent(traveller.currentNode.getPosition()))
                .collect(Collectors.toList());
        for (WorldNetworkTraveller matchingTraveller : matchingTravellers) {
            matchingTraveller.moveTo(newNetwork);
        }
    }

    @Override
    public UUID getNetworkID() {
        return this.id;
    }

    @Override
    public void update() {
        if (loadTravellers != null) {
            loadTravellers.run();
            loadTravellers = null;
        }

        // Use a copy, updating can add or remove travellers.
        List.copyOf(travellers.values()).forEach(WorldNetworkTraveller::update);

        removeUnregisteredTravellers();
    }

    private void removeUnregisteredTravellers() {
        if (travellersToUnregister.isEmpty())
            return;

        for (WorldNetworkTraveller traveller : travellersToUnregister) {
            if (traveller == null)
                continue;
            if (traveller.currentNode != WorldNetworkNode.NONE && isNodePresent(traveller.currentNode.getPosition())) {
                WorldNetworkNode node = getNode(traveller.currentNode.getPosition(), traveller.currentNode.getCapabilityFace());
                if (node != null)
                    node.unregisterTraveller(traveller);
            }
            travellers.remove(traveller.getId());
            markChanged(traveller.nextNode.getPosition());
        }
        travellersToUnregister.clear();
    }

    private void markChanged(BlockPos pos) {
        WorldNetworkDatabase.getNetworkDB(level).markChanged(pos);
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

        // Travellers aren't loaded yet, save them as is.
        ListTag travellerList = new ListTag();
        if (loadTravellers != null) {
            travellerList.addAll(unloadedTravellers.copy());
        }
        travellers.values().forEach(traveller -> travellerList.add(traveller.save()));
        compound.put("travellers", travellerList);
        return compound;
    }

    private void loadNodes(ListTag nodes) {
        int deserialized = 0;
        for (int i = 0; i < nodes.size(); i++) {
            CompoundTag nodeData = nodes.getCompoundOrEmpty(i);
            BlockPos pos = nodeData.read("pos", BlockPos.CODEC).orElse(null);
            if (pos == null)
                continue;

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
                    traveller.genPath();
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

    private static class NetworkSearch {
        private final Set<BlockPos> found = new HashSet<>();
        private final Queue<BlockPos> remaining = new ArrayDeque<>();

        private NetworkSearch(BlockPos startAt) {
            add(startAt);
        }

        private void add(BlockPos pos) {
            found.add(pos);
            remaining.add(pos);
        }

        private NetworkSearch merge(NetworkSearch other) {
            if (other.found.size() > found.size())
                return other.merge(this);

            found.addAll(other.found);
            remaining.addAll(other.remaining);
            return this;
        }
    }
}
