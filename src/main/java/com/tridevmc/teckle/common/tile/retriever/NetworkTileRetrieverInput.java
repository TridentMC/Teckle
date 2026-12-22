package com.tridevmc.teckle.common.tile.retriever;

import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.common.TeckleLog;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import com.tridevmc.teckle.common.worldnetwork.common.node.NodeContainer;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkEntryPoint;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkNode;
import com.tridevmc.teckle.common.worldnetwork.common.pathing.PathNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.*;

public class NetworkTileRetrieverInput extends NetworkTileRetrieverBase {

    /**
     * Everything the retriever can pull from, closest first.
     */
    protected final List<PathNode> sourceNodes = new ArrayList<>();

    public NetworkTileRetrieverInput(Level level, BlockPos pos, Direction face) {
        super(level, pos, face);
    }

    @Override
    public WorldNetworkNode createNode(IWorldNetwork network, BlockPos pos) {
        return new RetrieverEndpoint(network, pos, getCapabilityFace());
    }

    @Override
    public void setNode(WorldNetworkNode node) {
        boolean changed = node != getNode();
        super.setNode(node);

        if (changed && node != null) {
            sourceNodes.clear();
            for (NodeContainer nodeContainer : node.getNetwork().getNodes()) {
                if (nodeContainer.getNode().isEndpoint()) {
                    onNodeAdded(nodeContainer.getNode());
                }
            }
        }
    }

    @Override
    public boolean canAcceptTraveller(WorldNetworkTraveller traveller, Direction from) {
        return from == getCapabilityFace() && isSource(traveller.getEntryPoint().getPosition());
    }

    private boolean isSource(BlockPos pos) {
        return sourceNodes.stream().anyMatch(pN -> pN.realNode.getPosition().equals(pos));
    }

    @Override
    public Direction getCapabilityFace() {
        if (getLevel() != null && getLevel().isLoaded(getPos())) {
            BlockState state = getLevel().getBlockState(getPos());
            if (state.hasProperty(BlockStateProperties.FACING)) {
                setCapabilityFace(state.getValue(BlockStateProperties.FACING).getOpposite());
            }
        }

        return super.getCapabilityFace();
    }

    @Override
    public boolean listenToNetworkChange() {
        return true;
    }

    @Override
    public void onNodeAdded(WorldNetworkNode addedNode) {
        if (!addedNode.isEndpoint() || getNode() == null)
            return;

        List<PathNode> nodeStack = new ArrayList<>();
        Set<BlockPos> iteratedPositions = new HashSet<>();
        Map<BlockPos, Map<Direction, PathNode>> endpoints = new HashMap<>();
        IWorldNetwork network = getNode().getNetwork();

        nodeStack.add(new PathNode(null, getNode(), null));

        while (!nodeStack.isEmpty()) {
            PathNode pathNode = nodeStack.remove(nodeStack.size() - 1);

            for (Direction direction : Direction.values()) {
                BlockPos neighbourPos = pathNode.realNode.getPosition().relative(direction);

                if (!network.isNodePresent(neighbourPos, direction.getOpposite()) ||
                        iteratedPositions.contains(neighbourPos) ||
                        (endpoints.containsKey(neighbourPos) &&
                                endpoints.get(neighbourPos).containsKey(direction.getOpposite()))) {
                    continue;
                }

                WorldNetworkNode neighbourNode = network.getNode(neighbourPos, direction.getOpposite());

                if (addedNode.equals(neighbourNode)) {
                    endpoints.computeIfAbsent(neighbourPos, p -> new EnumMap<>(Direction.class))
                            .put(direction.getOpposite(), new PathNode(pathNode, neighbourNode, direction.getOpposite()));
                } else if (neighbourNode.canConnectTo(direction.getOpposite())) {
                    nodeStack.add(new PathNode(pathNode, neighbourNode, direction.getOpposite()));
                    iteratedPositions.add(neighbourPos);
                }
            }
        }

        for (Map<Direction, PathNode> faces : endpoints.values()) {
            for (PathNode endpoint : faces.values()) {
                if (sourceNodes.stream().noneMatch(pathNode -> pathNode.realNode.getPosition().equals(endpoint.realNode.getPosition())
                        && pathNode.faceFrom == endpoint.faceFrom)) {
                    sourceNodes.add(endpoint);
                }
            }
        }
        sourceNodes.sort(Comparator.comparingInt(pathNode -> pathNode.cost));
        TeckleLog.debug("Source node added {}, {} known sources", addedNode, sourceNodes.size());
    }

    @Override
    public void onNodeRemoved(WorldNetworkNode removedNode) {
        // Remove the node if it's known to us.
        sourceNodes.removeIf(pN -> pN.realNode.equals(removedNode) || pN.realNode.getPosition().equals(removedNode.getPosition()));
    }

    @Override
    public boolean isValidNetworkMember(IWorldNetwork network, Direction side) {
        return side == getCapabilityFace();
    }

    @Override
    public boolean canConnectTo(Direction side) {
        return side == getCapabilityFace();
    }

    public ItemStack acceptTraveller(WorldNetworkTraveller traveller) {
        ItemStack stack = traveller.getStack();
        if (!isSource(traveller.getEntryPoint().getPosition()))
            return stack;

        Map<String, Tag> additionalData = getColour() == null ? Map.of() : Map.of("colour", IntTag.valueOf(getColour().getId()));
        ItemStack remainder = getOutputTile().getNetworkAssistant(ItemStack.class).insertData(
                (WorldNetworkEntryPoint) getOutputTile().getNode(), getPos().relative(getCapabilityFace().getOpposite()),
                stack, additionalData, false, false);

        if (!remainder.isEmpty())
            remainder = bufferData.getHandler().insertItem(remainder, false);

        setTriggered();
        return remainder;
    }
}