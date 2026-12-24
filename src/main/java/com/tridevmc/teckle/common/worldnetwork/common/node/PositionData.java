package com.tridevmc.teckle.common.worldnetwork.common.node;

import com.tridevmc.teckle.api.IWorldNetwork;
import net.minecraft.core.BlockPos;

import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Stores all of the nodes at a position, for every network.
 */
public class PositionData {

    public final BlockPos pos;

    private final Map<UUID, List<NodeContainer>> nodeContainers = new HashMap<>();

    public PositionData(BlockPos pos) {
        this.pos = pos;
    }

    public void retainNetworks(Predicate<UUID> present) {
        nodeContainers.keySet().removeIf(present.negate());
    }

    public List<NodeContainer> getNodeContainers(UUID key) {
        return nodeContainers.getOrDefault(key, Collections.emptyList());
    }

    public Stream<NodeContainer> allNodeContainers() {
        return nodeContainers.values().stream().flatMap(List::stream);
    }

    public boolean removeNodeContainer(UUID key, NodeContainer nodeContainer) {
        boolean result = nodeContainers.containsKey(key) && nodeContainers.get(key).remove(nodeContainer);
        nodeContainers.values().removeIf(List::isEmpty);
        return result;
    }

    public boolean removeIf(UUID key, Predicate<NodeContainer> predicate) {
        boolean result = nodeContainers.containsKey(key) && nodeContainers.get(key).removeIf(predicate);
        nodeContainers.values().removeIf(List::isEmpty);
        return result;
    }

    public NodeContainer add(IWorldNetwork network, WorldNetworkNode node) {
        List<NodeContainer> containers = this.nodeContainers.computeIfAbsent(network.getNetworkID(), k -> new ArrayList<>());

        NodeContainer container = new NodeContainer();
        container.setNetwork(network);
        container.setNode(node);
        container.setPos(pos);
        container.setFacing(node.getCapabilityFace());

        containers.removeIf(oldContainer -> Objects.equals(oldContainer, container));
        containers.add(container);
        return container;
    }
}