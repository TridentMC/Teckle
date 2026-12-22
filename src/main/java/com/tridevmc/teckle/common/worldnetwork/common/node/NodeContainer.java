package com.tridevmc.teckle.common.worldnetwork.common.node;

import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.api.capabilities.WorldNetworkTile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import javax.annotation.Nullable;
import java.util.Objects;

/**
 * Contains information about a node on a given side of a position.
 */
public class NodeContainer {
    private BlockPos pos = BlockPos.ZERO;
    @Nullable
    private Direction facing;
    private IWorldNetwork network;
    private WorldNetworkNode node;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NodeContainer that = (NodeContainer) o;
        return Objects.equals(getPos(), that.getPos()) &&
                getFacing() == that.getFacing();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getPos(), getFacing());
    }

    public BlockPos getPos() {
        return pos;
    }

    public void setPos(BlockPos pos) {
        this.pos = pos;
    }

    @Nullable
    public Direction getFacing() {
        return facing;
    }

    public void setFacing(@Nullable Direction facing) {
        this.facing = facing;
    }

    public IWorldNetwork getNetwork() {
        return network;
    }

    public void setNetwork(IWorldNetwork network) {
        this.network = network;
    }

    public WorldNetworkNode getNode() {
        return node;
    }

    public void setNode(WorldNetworkNode node) {
        this.node = node;
    }

    public boolean isLoaded() {
        return getNode().isLoaded();
    }

    public WorldNetworkTile getNetworkTile() {
        return getNode().getNetworkTile();
    }

    public boolean hasNetworkTile() {
        return getNode().getNetworkTile() != null;
    }

    @Override
    public String toString() {
        return "NodeContainer{" +
                "pos=" + pos +
                ", facing=" + facing +
                ", network=" + network +
                ", node=" + node +
                '}';
    }
}