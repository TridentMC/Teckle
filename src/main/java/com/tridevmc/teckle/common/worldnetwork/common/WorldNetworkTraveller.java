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

import com.tridevmc.teckle.api.INodeSelector;
import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.common.network.messages.clientbound.TravellerDataMessage;
import com.tridevmc.teckle.common.network.messages.clientbound.TravellerMoveMessage;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkEndpoint;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkEntryPoint;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkNode;
import com.tridevmc.teckle.common.worldnetwork.common.pathing.EndpointData;
import com.tridevmc.teckle.common.worldnetwork.common.pathing.PathNode;
import com.tridevmc.teckle.common.worldnetwork.common.pathing.WorldNetworkPath;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.util.Util;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.lang3.tuple.ImmutablePair;

import javax.annotation.Nullable;
import java.util.*;
import java.util.stream.Collectors;

/**
 * A piece of tagCompound travelling to a node in the network.
 */
public class WorldNetworkTraveller {
    public static final WorldNetworkTraveller NONE = new WorldNetworkTraveller(new CompoundTag());
    public static final Map<WorldNetworkEntryPoint, List<RoundRobinEntry>> roundRobinMap = new HashMap<>();

    public IWorldNetwork network;
    public WorldNetworkNode previousNode = WorldNetworkNode.NONE, currentNode = WorldNetworkNode.NONE, nextNode = WorldNetworkNode.NONE;
    public WorldNetworkPath activePath;
    // The current distance travelled between our previous node, and the increment node.
    public float travelledDistance = 0F;
    public CompoundTag data;
    public List<ImmutablePair<WorldNetworkNode, Direction>> triedEndpoints = new ArrayList<>();
    public HashMap<String, IDropAction> dropActions = new HashMap<>();
    protected BlockPos source = WorldNetworkNode.NONE.getPosition();
    private Tag cachedStackTag;
    private ItemStack cachedStack = ItemStack.EMPTY;
    private INodeSelector nodeSelector = NodeSelectors.ANY;

    public WorldNetworkTraveller(CompoundTag data) {
        this.data = data;
        if (!this.data.contains("id"))
            this.data.store("id", UUIDUtil.CODEC, UUID.randomUUID());
    }

    public WorldNetworkTraveller(WorldNetworkEntryPoint entryPoint, CompoundTag data) {
        this(data);
        this.network = entryPoint.getNetwork();
        this.source = entryPoint.getPosition();
    }

    public static UUID getId(CompoundTag data) {
        return data.read("id", UUIDUtil.CODEC).orElse(Util.NIL_UUID);
    }

    public static ItemStack getStack(CompoundTag data, HolderLookup.Provider registries) {
        return data.read("stack", ItemStack.CODEC, registries.createSerializationContext(NbtOps.INSTANCE)).orElse(ItemStack.EMPTY);
    }

    public static void setStack(CompoundTag data, ItemStack stack, HolderLookup.Provider registries) {
        if (stack.isEmpty()) {
            data.remove("stack");
        } else {
            data.store("stack", ItemStack.CODEC, registries.createSerializationContext(NbtOps.INSTANCE), stack);
        }
    }

    public static Map<String, Tag> getExtraData(CompoundTag data) {
        Map<String, Tag> extra = new HashMap<>();
        for (String key : data.keySet()) {
            if (!key.equals("id") && !key.equals("stack"))
                extra.put(key, data.get(key));
        }
        return extra;
    }

    @Nullable
    public static DyeColor getColour(CompoundTag data) {
        return data.getInt("colour").map(DyeColor::byId).orElse(null);
    }

    public UUID getId() {
        return getId(data);
    }

    public ItemStack getStack() {
        Tag stackTag = data.get("stack");
        if (stackTag != cachedStackTag) {
            cachedStackTag = stackTag;
            cachedStack = getStack(data, network.getLevel().registryAccess());
        }
        return cachedStack.copy();
    }

    public void setStack(ItemStack stack) {
        setStack(data, stack, network.getLevel().registryAccess());
    }

    public static Direction getFacingFromVector(Vec3i vec) {
        for (Direction facing : Direction.values())
            if (vec.equals(facing.getUnitVec3i()))
                return facing;

        return Direction.DOWN;
    }

    public INodeSelector getNodeSelector() {
        return nodeSelector;
    }

    public void setNodeSelector(INodeSelector nodeSelector) {
        this.nodeSelector = nodeSelector;
    }

    /**
     * @return the position this was sent from, the source might not be there anymore.
     */
    public BlockPos getSource() {
        return source;
    }

    public Direction getFacingVector() {
        return getFacingFromVector(nextNode.getPosition().subtract(currentNode.getPosition())).getOpposite();
    }

    @Nullable
    private WorldNetworkNode getNeighbour(WorldNetworkNode node, Direction direction) {
        // The current node might have been replaced, so don't trust its neighbours.
        if (node == currentNode)
            return network.getNode(node.getPosition().relative(direction), direction.getOpposite());
        return node.getNeighbour(direction);
    }

    private List<EndpointData> findClosestEndpoints(PathNode root, boolean initial) {
        var nodeQueue = new ArrayDeque<PathNode>();
        var iteratedNodes = new ReferenceOpenHashSet<WorldNetworkNode>();
        var endpoints = new ArrayList<EndpointData>();
        EndpointData returnData = null;

        nodeQueue.add(root);
        iteratedNodes.add(root.realNode);

        while (!nodeQueue.isEmpty()) {
            var pathNode = nodeQueue.remove();
            if (!endpoints.isEmpty() && pathNode.cost >= endpoints.getFirst().cost)
                break; // Everything else is further away.

            for (var direction : Direction.values()) {
                var side = direction.getOpposite();
                var neighbourNode = getNeighbour(pathNode.realNode, direction);
                if (neighbourNode == null || iteratedNodes.contains(neighbourNode))
                    continue;

                var isSource = source.equals(neighbourNode.getPosition());
                if (initial && isSource || !neighbourNode.canAcceptTraveller(this, side))
                    continue;

                if (canDeliverTo(neighbourNode, side)) {
                    endpoints.add(new EndpointData(new PathNode(pathNode, neighbourNode, side), side));
                } else if (isSource && neighbourNode.isTerminal()) {
                    if (returnData == null)
                        returnData = getReturnData(pathNode, neighbourNode, side);
                } else if (!neighbourNode.isEndpoint() && neighbourNode.canConnectTo(side)) {
                    nodeQueue.add(new PathNode(pathNode, neighbourNode, side));
                    iteratedNodes.add(neighbourNode);
                }
            }
        }

        // Nowhere to go, send it back.
        if (endpoints.isEmpty() && returnData != null)
            endpoints.add(returnData);

        return endpoints;
    }

    private boolean canDeliverTo(WorldNetworkNode node, Direction side) {
        return node.isEndpoint()
                && !triedEndpoints.contains(new ImmutablePair<>(node, side))
                && nodeSelector.canSelect(node, side);
    }

    private EndpointData getReturnData(PathNode from, WorldNetworkNode sourceNode, Direction side) {
        var endpoint = sourceNode instanceof WorldNetworkEntryPoint entryPoint ? entryPoint.getEndpoint() : sourceNode;
        return new EndpointData(new PathNode(from, endpoint, side), side);
    }

    @Nullable
    private EndpointData findFurthestNode(PathNode cameFrom) {
        Queue<PathNode> nodeQueue = new ArrayDeque<>();
        Set<WorldNetworkNode> iteratedNodes = new ReferenceOpenHashSet<>();
        PathNode furthest = null;

        // Don't mark the current node as iterated, going back and forth is better than nothing.
        nodeQueue.add(new PathNode(cameFrom, currentNode, null));

        while (!nodeQueue.isEmpty()) {
            PathNode pathNode = nodeQueue.poll();

            for (Direction direction : Direction.values()) {
                Direction side = direction.getOpposite();
                WorldNetworkNode neighbourNode = getNeighbour(pathNode.realNode, direction);
                if (neighbourNode == null || iteratedNodes.contains(neighbourNode) || neighbourNode.isEndpoint() || !neighbourNode.canAcceptTraveller(this, side))
                    continue;

                PathNode neighbourPathNode = new PathNode(pathNode, neighbourNode, side);
                if (furthest == null || neighbourPathNode.cost > furthest.cost)
                    furthest = neighbourPathNode;
                nodeQueue.add(neighbourPathNode);
                iteratedNodes.add(neighbourNode);
            }
        }

        return furthest == null ? null : new EndpointData(furthest, furthest.faceFrom);
    }

    public void genPath() {
        // Past the middle of the tube, the only way to go somewhere else is back from the next node.
        boolean turnBack = travelledDistance > 0.5F;
        var cameFrom = new PathNode(null, turnBack ? nextNode : previousNode, null);

        var destination = findDestination(cameFrom);
        if (destination == null) {
            // Everything has been tried already, start over.
            triedEndpoints.clear();
            destination = findDestination(cameFrom);
        }
        if (destination == null)
            destination = findFurthestNode(cameFrom);
        if (destination == null)
            return;

        activePath = WorldNetworkPath.createPath(destination);
        previousNode = activePath.next();
        currentNode = activePath.next();
        nextNode = activePath.next();
        network = currentNode.getNetwork();
        if (turnBack)
            travelledDistance = 1F - travelledDistance;
    }

    @Nullable
    private EndpointData findDestination(PathNode cameFrom) {
        var endpoints = findClosestEndpoints(new PathNode(cameFrom, currentNode, null), false);
        return endpoints.isEmpty() ? null : endpoints.getFirst();
    }

    /**
     * Attempt to generate an initial path for this item, return false if not possible.
     *
     * @return
     */
    public boolean genInitialPath(WorldNetworkEntryPoint entryPoint) {
        BlockPos startPos = entryPoint.getPosition().relative(entryPoint.getOutputFace());

        if (!network.isNodePresent(startPos))
            return false;

        Direction startFace = entryPoint.getOutputFace().getOpposite();
        List<EndpointData> sortedEndpointData = findClosestEndpoints(new PathNode(null, network.getNode(startPos, startFace), startFace), true);

        // Round robin checks, kind of messy but works.
        if (!sortedEndpointData.isEmpty()) {
            applyRoundRobin(entryPoint, sortedEndpointData);
        }

        if (sortedEndpointData.isEmpty())
            return false;

        PathNode node = sortedEndpointData.get(0).node;
        while (node.from != null) {
            node = node.from;
        }
        node.from = new PathNode(null, entryPoint, null);
        WorldNetworkPath path = WorldNetworkPath.createPath(sortedEndpointData.get(0));

        this.activePath = path;
        this.previousNode = path.next();
        this.currentNode = path.next();
        this.nextNode = path.next();
        this.travelledDistance = -0.25F;
        this.currentNode.registerTraveller(this);
        return true;
    }

    private void applyRoundRobin(WorldNetworkEntryPoint entryPoint, List<EndpointData> sortedEndpointData) {
        int lowestCost = sortedEndpointData.get(0).cost;
        List<EndpointData> lowestCostingEndpoints = sortedEndpointData.stream()
                .filter(endpointData -> endpointData.cost == lowestCost).collect(Collectors.toList());
        List<RoundRobinEntry> endpointDataToRemove = new ArrayList<>();

        // More than one endpoint of equal value.
        if (lowestCostingEndpoints.size() <= 1)
            return;

        List<RoundRobinEntry> roundRobinData;
        if (roundRobinMap.containsKey(entryPoint)) {
            roundRobinData = roundRobinMap.get(entryPoint);
            for (EndpointData lowestCostingEndpoint : lowestCostingEndpoints) {
                if (roundRobinData.stream().noneMatch(e -> e.endpoint().equals(lowestCostingEndpoint))) {
                    roundRobinData.add(new RoundRobinEntry(lowestCostingEndpoint, false));
                }
            }
        } else {
            roundRobinData = new ArrayList<>();
            roundRobinMap.put(entryPoint, roundRobinData);
        }

        // Quick clean of the data, remove any dormant nodes.
        roundRobinData.removeIf(e -> e.endpoint().node.realNode.getNetwork() == null
                || !e.endpoint().node.realNode.getNetwork().isNodePresent(e.endpoint().pos));
        for (RoundRobinEntry roundRobinDatum : roundRobinData) {
            if (lowestCostingEndpoints.contains(roundRobinDatum.endpoint()) && roundRobinDatum.used()) {
                endpointDataToRemove.add(roundRobinDatum);
            }
        }

        // Same amount of lowest endpoints as there are to remove, clear the list of round robin data.
        if (lowestCostingEndpoints.size() == endpointDataToRemove.size()) {
            for (RoundRobinEntry entry : endpointDataToRemove) {
                if (sortedEndpointData.indexOf(entry.endpoint()) == 0) {
                    // Prevents the initial round robin destination from getting used twice.
                    roundRobinData.remove(entry);
                    roundRobinData.add(new RoundRobinEntry(entry.endpoint(), true));
                    continue;
                }

                roundRobinData.remove(entry);
            }
        } else {
            sortedEndpointData.removeIf(endpointData -> endpointDataToRemove.stream().anyMatch(e -> endpointData.equals(e.endpoint())));

            // Mark the one being used as satisfied.
            if (!sortedEndpointData.isEmpty()) {
                EndpointData used = sortedEndpointData.get(0);
                roundRobinData.removeIf(e -> e.endpoint().equals(used));
                roundRobinData.add(new RoundRobinEntry(used, true));
            }
        }
    }

    public void update() {
        if (!network.isNodePresent(currentNode.getPosition())) {
            // Unregister before dropping because drop actions will empty our nbt.
            this.network.unregisterTraveller(this, false, true);
            dropActions.values().forEach(action -> action.dropToWorld(WorldNetworkTraveller.this));
            return;
        }

        if (!currentNode.isLoaded())
            return;

        if (travelledDistance >= 0.5F) {
            if (!network.isNodePresent(nextNode.getPosition()) || !nextNode.isEndpoint() && !nextNode.canAcceptTraveller(this, getFacingVector())) {
                Direction injectionFace = getFacingFromVector(activePath.getEnd().realNode.getPosition().subtract(activePath.getEnd().from.realNode.getPosition())).getOpposite();
                triedEndpoints.add(new ImmutablePair<>(activePath.getEnd().realNode, injectionFace));
                quickRepath();
            } else if (travelledDistance >= 1F) {
                if (nextNode.isEndpoint()) {
                    if (travelledDistance >= 1.25F) {
                        travelledDistance = 0F;
                        Direction injectionFace = getFacingFromVector(nextNode.getPosition().subtract(currentNode.getPosition())).getOpposite();
                        boolean didInject = ((WorldNetworkEndpoint) nextNode).inject(this, injectionFace);

                        if (!didInject) {
                            triedEndpoints.add(new ImmutablePair<>(nextNode, injectionFace));
                            previousNode.unregisterTraveller(this);
                            currentNode.unregisterTraveller(this);
                            WorldNetworkPath lastPath = activePath;
                            travelledDistance = 1.25F;
                            genPath();
                            if (activePath == lastPath)
                                travelledDistance = -1.15F; // Wait a bit before trying again.
                            currentNode.registerTraveller(this);
                            sendRegister();
                        } else {
                            network.unregisterTraveller(this, false, true);
                        }
                    }
                } else if (nextNode.getPosition().equals(activePath.getEnd().realNode.getPosition())) {
                    // Got to the furthest node, try and find somewhere to go again.
                    currentNode.unregisterTraveller(this);
                    travelledDistance -= 1F;
                    previousNode = currentNode;
                    currentNode = nextNode;
                    genPath();
                    currentNode.registerTraveller(this);
                    sendRegister();
                } else {
                    travelledDistance -= 1F;
                    previousNode = currentNode;
                    currentNode = nextNode;
                    nextNode = activePath.next();

                    previousNode.unregisterTraveller(this);
                    currentNode.registerTraveller(this);
                }
            }
        }

        travelledDistance += 1F / 10F;
    }

    public void quickRepath() {
        previousNode.unregisterTraveller(this);
        currentNode.unregisterTraveller(this);
        genPath();
        currentNode.registerTraveller(this);

        if (travelledDistance > 0.5F)
            travelledDistance = 0.5F;
        sendRegister();
    }

    private void sendRegister() {
        TravellerDataMessage message = new TravellerDataMessage(TravellerDataMessage.Action.REGISTER, this, true);
        message.travelledDistance = travelledDistance;
        message.sendToAllWatching(network.getLevel(), currentNode.getPosition());
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("travelled", travelledDistance);
        tag.put("data", data.copy());
        tag.store("entrypoint", BlockPos.CODEC, source);
        tag.store("selector", NodeSelectors.CODEC, nodeSelector);
        saveNode(tag, "curnode", currentNode);
        saveNode(tag, "prevnode", previousNode);
        saveNode(tag, "nextnode", nextNode);

        ListTag tried = new ListTag();
        for (ImmutablePair<WorldNetworkNode, Direction> triedEndpoint : triedEndpoints) {
            if (triedEndpoint.getLeft() == null)
                continue;
            CompoundTag entry = new CompoundTag();
            saveNode(entry, "node", triedEndpoint.getLeft());
            entry.store("side", Direction.CODEC, triedEndpoint.getRight());
            tried.add(entry);
        }
        tag.put("tried", tried);

        ListTag actions = new ListTag();
        dropActions.keySet().forEach(key -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("key", key);
            actions.add(entry);
        });
        tag.put("actions", actions);

        return tag;
    }

    private static void saveNode(CompoundTag tag, String key, WorldNetworkNode node) {
        tag.store(key, BlockPos.CODEC, node.getPosition());
        if (node.getCapabilityFace() != null)
            tag.store(key + "face", Direction.CODEC, node.getCapabilityFace());
    }

    @Nullable
    private WorldNetworkNode loadNode(CompoundTag tag, String key) {
        BlockPos pos = tag.read(key, BlockPos.CODEC).orElse(WorldNetworkNode.NONE.getPosition());
        Direction face = tag.read(key + "face", Direction.CODEC).orElse(null);
        return network.getNode(pos, face);
    }

    private WorldNetworkNode loadNodeOrPosition(CompoundTag tag, String key) {
        WorldNetworkNode node = loadNode(tag, key);
        return node != null ? node : new WorldNetworkNode(null, tag.read(key, BlockPos.CODEC).orElse(WorldNetworkNode.NONE.getPosition()), null);
    }

    public void load(CompoundTag tag) {
        travelledDistance = tag.getFloatOr("travelled", 0);
        data = tag.getCompoundOrEmpty("data");

        source = tag.read("entrypoint", BlockPos.CODEC).orElse(WorldNetworkNode.NONE.getPosition());
        nodeSelector = tag.read("selector", NodeSelectors.CODEC).orElse(NodeSelectors.ANY);
        previousNode = loadNodeOrPosition(tag, "prevnode");
        currentNode = loadNode(tag, "curnode");
        nextNode = loadNodeOrPosition(tag, "nextnode");

        ListTag tried = tag.getListOrEmpty("tried");
        for (int i = 0; i < tried.size(); i++) {
            CompoundTag entry = tried.getCompoundOrEmpty(i);
            WorldNetworkNode node = loadNode(entry, "node");
            entry.read("side", Direction.CODEC).ifPresent(side -> triedEndpoints.add(new ImmutablePair<>(node, side)));
        }

        ListTag actions = tag.getListOrEmpty("actions");
        for (int i = 0; i < actions.size(); i++) {
            String key = actions.getCompoundOrEmpty(i).getStringOr("key", "");
            if (!dropActions.containsKey(key) && DropActions.ACTIONS.containsKey(key)) {
                dropActions.put(key, DropActions.ACTIONS.get(key));
            }
        }
    }

    @Override
    public WorldNetworkTraveller clone() {
        WorldNetworkTraveller traveller = new WorldNetworkTraveller(this.data.copy());
        traveller.data.store("id", UUIDUtil.CODEC, UUID.randomUUID());
        traveller.network = network;
        traveller.currentNode = currentNode;
        traveller.activePath = activePath;
        traveller.source = source;
        traveller.nodeSelector = nodeSelector;
        traveller.nextNode = nextNode;
        traveller.previousNode = previousNode;
        traveller.travelledDistance = travelledDistance;
        traveller.triedEndpoints.addAll(triedEndpoints);
        return traveller;
    }

    public void moveTo(IWorldNetwork newNetwork) {
        IWorldNetwork prevNetwork = this.network;
        prevNetwork.unregisterTraveller(this, true, false);
        this.network = newNetwork;
        this.network.registerTraveller(this, false);

        //TODO: Handle purgatory.
        if (!network.isNodePresent(currentNode.getPosition())) {
            dropActions.values().forEach(action -> action.dropToWorld(WorldNetworkTraveller.this));
            this.network.unregisterTraveller(this, true, false);
            return;
        }

        if (!network.isNodePresent(nextNode.getPosition())) {
            WorldNetworkPath lastPath = activePath;
            genPath();
            if (activePath != lastPath)
                sendRegister();
            return;
        }

        new TravellerMoveMessage(this).sendToAllWatching(network.getLevel(), currentNode.getPosition());
    }

    public record RoundRobinEntry(EndpointData endpoint, boolean used) {
    }
}