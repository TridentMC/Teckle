package com.tridevmc.teckle.common.tile.sortingmachine;

import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.pullmode.PullMode;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.sortmode.SortMode;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

public class NetworkTileSortingMachineInput extends NetworkTileSortingMachineBase {

    public NetworkTileSortingMachineInput(Level level, BlockPos pos, Direction face) {
        super(level, pos, face);
    }

    @Override
    public Direction getCapabilityFace() {
        Direction facing = getMachineFacing();
        if (facing != null) {
            setCapabilityFace(facing.getOpposite());
        }

        return super.getCapabilityFace();
    }

    @Override
    public SortMode getSortMode() {
        return getOutputTile().getSortMode();
    }

    @Override
    public PullMode getPullMode() {
        return getOutputTile().getPullMode();
    }

    @Override
    public boolean isValidNetworkMember(IWorldNetwork network, Direction side) {
        return side == getCapabilityFace();
    }

    @Override
    public boolean canConnectTo(Direction side) {
        return side == getCapabilityFace();
    }

    @Override
    public WorldNetworkNode createNode(IWorldNetwork network, BlockPos pos) {
        return new SortingMachineEndpoint(network, pos, getCapabilityFace());
    }

    @Override
    public boolean canAcceptTraveller(WorldNetworkTraveller traveller, Direction from) {
        return getSortMode().canAcceptTraveller(this, traveller, from);
    }
}