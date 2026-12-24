package com.tridevmc.teckle.common.tile.retriever;

import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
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

import java.util.ArrayDeque;
import java.util.Map;
import java.util.function.Predicate;

public class NetworkTileRetrieverInput extends NetworkTileRetrieverBase {

    public NetworkTileRetrieverInput(Level level, BlockPos pos, Direction face) {
        super(level, pos, face);
    }

    @Override
    public WorldNetworkNode createNode(IWorldNetwork network, BlockPos pos) {
        return new RetrieverEndpoint(network, pos, getCapabilityFace());
    }

    public void searchSources(Predicate<PathNode> useSource) {
        var nodeQueue = new ArrayDeque<PathNode>();
        var iteratedNodes = new ReferenceOpenHashSet<WorldNetworkNode>();
        nodeQueue.add(new PathNode(null, getNode(), null));
        iteratedNodes.add(getNode());

        while (!nodeQueue.isEmpty()) {
            var pathNode = nodeQueue.remove();
            for (var direction : Direction.values()) {
                var side = direction.getOpposite();
                var neighbourNode = pathNode.realNode.getNeighbour(direction);
                if (neighbourNode == null || iteratedNodes.contains(neighbourNode))
                    continue;

                var neighbour = new PathNode(pathNode, neighbourNode, side);
                if (neighbourNode.isEndpoint()) {
                    if (useSource.test(neighbour))
                        return;
                } else if (neighbourNode.canConnectTo(side)) {
                    nodeQueue.add(neighbour);
                    iteratedNodes.add(neighbourNode);
                }
            }
        }
    }

    @Override
    public boolean canAcceptTraveller(WorldNetworkTraveller traveller, Direction from) {
        return from == getCapabilityFace() && isSource(traveller.getSource());
    }

    private boolean isSource(BlockPos pos) {
        return !pos.equals(getPos()) && getNode().getNetwork().getNodeContainersAtPosition(pos).stream()
                .anyMatch(container -> container.getNode().isEndpoint());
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
    public boolean isValidNetworkMember(IWorldNetwork network, Direction side) {
        return side == getCapabilityFace();
    }

    @Override
    public boolean canConnectTo(Direction side) {
        return side == getCapabilityFace();
    }

    public ItemStack acceptTraveller(WorldNetworkTraveller traveller) {
        ItemStack stack = traveller.getStack();
        if (!isSource(traveller.getSource()))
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