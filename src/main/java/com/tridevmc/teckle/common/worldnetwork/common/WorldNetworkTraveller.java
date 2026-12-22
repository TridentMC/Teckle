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
import com.tridevmc.teckle.common.TeckleLog;
import com.tridevmc.teckle.common.network.messages.clientbound.TravellerDataMessage;
import com.tridevmc.teckle.common.network.messages.clientbound.TravellerMoveMessage;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkEndpoint;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkEntryPoint;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkNode;
import com.tridevmc.teckle.common.worldnetwork.common.pathing.EndpointData;
import com.tridevmc.teckle.common.worldnetwork.common.pathing.PathNode;
import com.tridevmc.teckle.common.worldnetwork.common.pathing.WorldNetworkPath;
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
import java.util.function.BiPredicate;
import java.util.stream.Collectors;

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
    protected WorldNetworkEntryPoint entryPoint;
    private BiPredicate<WorldNetworkNode, Direction> endpointPredicate = (o0, o1) -> true;

    public WorldNetworkTraveller(CompoundTag data) {
        this.entryPoint = null;
        this.data = data;
        if (!this.data.contains("id"))
            this.data.store("id", UUIDUtil.CODEC, UUID.randomUUID());
    }

    public WorldNetworkTraveller(WorldNetworkEntryPoint entryPoint, CompoundTag data) {
        this(data);
        this.network = entryPoint.getNetwork();
        this.entryPoint = entryPoint;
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

    /**
     * The data other than the stack and id, for copying over to a new traveller.
     */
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
        return getStack(data, network.getLevel().registryAccess());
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

    public BiPredicate<WorldNetworkNode, Direction> getEndpointPredicate() {
        return endpointPredicate;
    }

    public void setEndpointPredicate(BiPredicate<WorldNetworkNode, Direction> endpointPredicate) {
        this.endpointPredicate = endpointPredicate;
    }

    public WorldNetworkEntryPoint getEntryPoint() {
        return entryPoint;
    }

    public Direction getFacingVector() {
        return getFacingFromVector(nextNode.getPosition().subtract(currentNode.getPosition())).getOpposite();
    }

    public void genPath(boolean attemptReroute) {
        List<PathNode> nodeStack = new ArrayList<>();
        List<BlockPos> iteratedPositions = new ArrayList<>();
        HashMap<BlockPos, HashMap<Direction, EndpointData>> endpoints = new HashMap<>();

        nodeStack.add(new PathNode(null, currentNode, null));

        while (!nodeStack.isEmpty()) {
            PathNode pathNode = nodeStack.remove(nodeStack.size() - 1);

            for (Direction direction : Direction.values()) {
                BlockPos neighbourPos = pathNode.realNode.getPosition().relative(direction);

                if (!network.isNodePresent(neighbourPos, direction.getOpposite()) ||
                        iteratedPositions.contains(neighbourPos) ||
                        endpoints.containsKey(neighbourPos) && endpoints.get(neighbourPos).containsKey(direction.getOpposite())) {
                    continue;
                }

                WorldNetworkNode neighbourNode = network.getNode(neighbourPos, direction.getOpposite());

                if (neighbourNode.canAcceptTraveller(this, direction.getOpposite())) {
                    if (!endpoints.containsKey(neighbourPos)) {
                        endpoints.put(neighbourPos, new HashMap<>());
                    }

                    if (isValidEndpoint(this, pathNode.realNode.getPosition(), neighbourPos) && endpointPredicate.test(neighbourNode, direction.getOpposite())) {
                        endpoints.get(neighbourPos).put(direction.getOpposite(),
                                new EndpointData(new PathNode(pathNode, neighbourNode, direction.getOpposite()),
                                        direction.getOpposite()));
                    } else if (entryPoint.getPosition().equals(neighbourPos) && entryPoint.getNetwork() == network) {
                        PathNode nextNode = new PathNode(pathNode, entryPoint.getEndpoint(), direction.getOpposite());
                        nextNode.cost = Integer.MAX_VALUE;
                        endpoints.get(neighbourPos).put(direction.getOpposite(), new EndpointData(nextNode, direction.getOpposite()));
                    } else {
                        if (neighbourNode.canConnectTo(direction.getOpposite())) {
                            nodeStack.add(new PathNode(pathNode, neighbourNode, direction.getOpposite()));
                            iteratedPositions.add(neighbourPos);
                        }
                    }
                }
            }
        }

        List<EndpointData> sortedEndpointData = collectEndpoints(endpoints);
        sortedEndpointData.sort(Comparator.comparingInt(o -> o.cost));

        if (sortedEndpointData.isEmpty() && attemptReroute) {
            WorldNetworkPath lastPath = this.activePath;
            triedEndpoints.clear();
            genPath(false);

            if (this.activePath != lastPath)
                return;

            nodeStack = new ArrayList<>();
            iteratedPositions = new ArrayList<>();
            endpoints = new HashMap<>();

            nodeStack.add(new PathNode(null, currentNode, null));

            while (!nodeStack.isEmpty()) {
                PathNode pathNode = nodeStack.remove(nodeStack.size() - 1);

                for (Direction direction : Direction.values()) {
                    BlockPos neighbourPos = pathNode.realNode.getPosition().relative(direction);

                    if (!network.isNodePresent(neighbourPos, direction.getOpposite()) ||
                            iteratedPositions.contains(neighbourPos) ||
                            endpoints.containsKey(neighbourPos) && endpoints.get(neighbourPos).containsKey(direction.getOpposite())) {
                        continue;
                    }

                    WorldNetworkNode neighbourNode = network.getNode(neighbourPos, direction.getOpposite());
                    PathNode neighbourPathNode = new PathNode(pathNode, neighbourNode, direction.getOpposite());

                    if (neighbourNode.canAcceptTraveller(this, direction.getOpposite())) {
                        if (!endpoints.containsKey(neighbourPos)) {
                            endpoints.put(neighbourPos, new HashMap<>());
                        }

                        if (!isValidEndpoint(this, pathNode.realNode.getPosition(), neighbourPos) || !endpointPredicate.test(neighbourNode, direction.getOpposite())) {
                            nodeStack.add(new PathNode(pathNode, neighbourNode, direction.getOpposite()));
                            endpoints.get(neighbourPos).put(direction.getOpposite(), new EndpointData(neighbourPathNode, direction.getOpposite()));
                        }
                        iteratedPositions.add(neighbourPos);
                    }
                }
            }

            sortedEndpointData = collectEndpoints(endpoints);
            sortedEndpointData.sort((o1, o2) -> Integer.compare(o2.cost, o1.cost));
        }

        if (sortedEndpointData.isEmpty())
            return;

        WorldNetworkPath path = WorldNetworkPath.createPath(sortedEndpointData.get(0));

        this.previousNode = path.next();
        this.currentNode = path.next();
        this.nextNode = path.next();
        this.activePath = path;
        this.travelledDistance = -0.10F;
        this.network = currentNode.getNetwork();
    }

    private static List<EndpointData> collectEndpoints(Map<BlockPos, HashMap<Direction, EndpointData>> endpoints) {
        return endpoints.values().stream().flatMap(e -> e.values().stream()).collect(Collectors.toList());
    }

    /**
     * Generate the initial path for a traveller.
     *
     * @return true if the path is possible, false otherwise.
     */
    public boolean genInitialPath() {
        BlockPos startPos = this.entryPoint.getPosition().relative(entryPoint.getOutputFace());

        if (!network.isNodePresent(startPos))
            return false;

        List<PathNode> nodeStack = new ArrayList<>();
        List<BlockPos> iteratedPositions = new ArrayList<>();
        HashMap<BlockPos, HashMap<Direction, EndpointData>> endpoints = new HashMap<>();

        nodeStack.add(new PathNode(null, network.getNode(startPos, entryPoint.getOutputFace().getOpposite()), entryPoint.getOutputFace().getOpposite()));

        while (!nodeStack.isEmpty()) {
            PathNode pathNode = nodeStack.remove(nodeStack.size() - 1);

            for (Direction direction : Direction.values()) {
                BlockPos neighbourPos = pathNode.realNode.getPosition().relative(direction);

                if (!network.isNodePresent(neighbourPos) || neighbourPos.equals(entryPoint.getPosition()) ||
                        iteratedPositions.contains(neighbourPos) ||
                        endpoints.containsKey(neighbourPos) && endpoints.get(neighbourPos).containsKey(direction.getOpposite())) {
                    continue;
                }

                WorldNetworkNode neighbourNode = network.getNode(neighbourPos, direction.getOpposite());

                if (neighbourNode != null && neighbourNode.canAcceptTraveller(this, direction.getOpposite())) {
                    if (isValidEndpoint(this, pathNode.realNode.getPosition(), neighbourPos) && endpointPredicate.test(neighbourNode, direction.getOpposite())) {
                        if (!endpoints.containsKey(neighbourPos)) {
                            endpoints.put(neighbourPos, new HashMap<>());
                        }

                        endpoints.get(neighbourPos).put(direction.getOpposite(),
                                new EndpointData(new PathNode(pathNode, neighbourNode, direction.getOpposite()),
                                        direction.getOpposite()));
                    } else {
                        if (neighbourNode.canConnectTo(direction.getOpposite())) {
                            nodeStack.add(new PathNode(pathNode, neighbourNode, direction.getOpposite()));
                            iteratedPositions.add(neighbourPos);
                        }
                    }
                }
            }
        }

        List<EndpointData> sortedEndpointData = collectEndpoints(endpoints);
        sortedEndpointData.sort(Comparator.comparingInt(o -> o.cost));

        // Round robin checks, kind of messy but works.
        if (!sortedEndpointData.isEmpty()) {
            applyRoundRobin(sortedEndpointData);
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

    private void applyRoundRobin(List<EndpointData> sortedEndpointData) {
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

    public boolean isValidEndpoint(WorldNetworkTraveller traveller, BlockPos from, BlockPos endPoint) {
        Direction face = getFacingFromVector(endPoint.subtract(from));
        WorldNetworkNode node = network.getNode(endPoint, face.getOpposite());

        return node != null
                && !traveller.triedEndpoints.contains(new ImmutablePair<>(node, face.getOpposite()))
                && node.isEndpoint()
                && node.canAcceptTraveller(traveller, getFacingFromVector(from.subtract(endPoint)));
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
                            sendUnregister();
                            triedEndpoints.add(new ImmutablePair<>(nextNode, injectionFace));
                            previousNode.unregisterTraveller(this);
                            currentNode.unregisterTraveller(this);
                            genPath(true);
                            currentNode.registerTraveller(this);
                            travelledDistance = -1.15F;
                            sendRegister();
                        } else {
                            network.unregisterTraveller(this, false, true);
                        }
                    }
                } else if (nextNode.getPosition().equals(activePath.getEnd().realNode.getPosition())) {
                    if (travelledDistance >= 1.25F) {
                        previousNode.unregisterTraveller(this);
                        currentNode.unregisterTraveller(this);
                        genPath(true);
                        sendUnregister();
                        travelledDistance = -1.1F;
                        sendRegister();
                    }
                } else {
                    travelledDistance = 0;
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
        genPath(true);
        currentNode.registerTraveller(this);

        sendUnregister();
        if (travelledDistance > 0.5F)
            travelledDistance = 0.5F;
        sendRegister();
    }

    private void sendUnregister() {
        new TravellerDataMessage(TravellerDataMessage.Action.UNREGISTER, this)
                .sendToAllWatching(network.getLevel(), currentNode.getPosition());
    }

    private void sendRegister() {
        TravellerDataMessage message = new TravellerDataMessage(TravellerDataMessage.Action.REGISTER, this, true);
        message.travelledDistance = travelledDistance;
        message.sendToAllWatching(network.getLevel(), currentNode.getPosition());
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("travelled", travelledDistance);
        tag.put("data", data);
        saveNode(tag, "entrypoint", entryPoint);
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
        BlockPos pos = tag.read(key, BlockPos.CODEC).orElse(BlockPos.ZERO);
        Direction face = tag.read(key + "face", Direction.CODEC).orElse(null);
        return network.getNode(pos, face);
    }

    public void load(CompoundTag tag) {
        travelledDistance = tag.getFloatOr("travelled", 0);
        data = tag.getCompoundOrEmpty("data");

        entryPoint = (WorldNetworkEntryPoint) loadNode(tag, "entrypoint");
        previousNode = loadNode(tag, "prevnode");
        currentNode = loadNode(tag, "curnode");
        nextNode = loadNode(tag, "nextnode");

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
        traveller.entryPoint = entryPoint;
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

        // TODO: Handle the entry point no longer being in the network.

        if (!network.isNodePresent(currentNode.getPosition())) {
            dropActions.values().forEach(action -> action.dropToWorld(WorldNetworkTraveller.this));
            this.network.unregisterTraveller(this, true, false);
            return;
        }

        if (!network.isNodePresent(nextNode.getPosition())) {
            genPath(true);
            return;
        }

        new TravellerMoveMessage(this).sendToAllWatching(network.getLevel(), currentNode.getPosition());
    }

    public record RoundRobinEntry(EndpointData endpoint, boolean used) {
    }
}