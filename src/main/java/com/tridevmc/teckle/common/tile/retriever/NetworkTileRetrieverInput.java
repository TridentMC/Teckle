package com.tridevmc.teckle.common.tile.retriever;

import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.common.TeckleLog;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import com.tridevmc.teckle.common.worldnetwork.common.node.NodeContainer;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkEntryPoint;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkNode;
import com.tridevmc.teckle.common.worldnetwork.common.pathing.PathNode;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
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
    private final List<PathNode> sourceNodes = new ArrayList<>();
    private boolean sourcesOutdated = true;

    public NetworkTileRetrieverInput(Level level, BlockPos pos, Direction face) {
        super(level, pos, face);
    }

    @Override
    public WorldNetworkNode createNode(IWorldNetwork network, BlockPos pos) {
        return new RetrieverEndpoint(network, pos, getCapabilityFace());
    }

    @Override
    public void setNode(WorldNetworkNode node) {
        super.setNode(node);
        sourcesOutdated = true;
    }

    @Override
    public List<PathNode> getSourceNodes() {
        if (sourcesOutdated && getNode() != null) {
            sourcesOutdated = false;
            findSources();
        }
        return sourceNodes;
    }

    private void findSources() {
        sourceNodes.clear();
        Queue<PathNode> nodeQueue = new ArrayDeque<>();
        Set<WorldNetworkNode> iteratedNodes = new ReferenceOpenHashSet<>();
        nodeQueue.add(new PathNode(null, getNode(), null));
        iteratedNodes.add(getNode());

        while (!nodeQueue.isEmpty()) {
            PathNode pathNode = nodeQueue.poll();

            for (Direction direction : Direction.values()) {
                Direction side = direction.getOpposite();
                WorldNetworkNode neighbourNode = pathNode.realNode.getNeighbour(direction);
                if (neighbourNode == null || iteratedNodes.contains(neighbourNode))
                    continue;

                if (neighbourNode.isEndpoint()) {
                    sourceNodes.add(new PathNode(pathNode, neighbourNode, side));
                } else if (neighbourNode.canConnectTo(side)) {
                    nodeQueue.add(new PathNode(pathNode, neighbourNode, side));
                    iteratedNodes.add(neighbourNode);
                }
            }
        }
    }

    @Override
    public boolean canAcceptTraveller(WorldNetworkTraveller traveller, Direction from) {
        return from == getCapabilityFace() && isSource(traveller.getEntryPoint().getPosition());
    }

    private boolean isSource(BlockPos pos) {
        return getSourceNodes().stream().anyMatch(pN -> pN.realNode.getPosition().equals(pos));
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
        sourcesOutdated = true;
    }

    @Override
    public void onNodeRemoved(WorldNetworkNode removedNode) {
        sourcesOutdated = true;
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