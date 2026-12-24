package com.tridevmc.teckle.common.tile.sortingmachine;

import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkEndpoint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

public class SortingMachineEndpoint extends WorldNetworkEndpoint {
    public SortingMachineEndpoint(IWorldNetwork network, BlockPos position, Direction capabilityFace) {
        super(network, position, capabilityFace);
    }

    @Override
    public boolean inject(WorldNetworkTraveller traveller, Direction from) {
        TileSortingMachine sortingMachine = (TileSortingMachine) this.getNetworkTile().getBlockEntity();
        if (sortingMachine == null)
            return false;

        ItemStack remaining = sortingMachine.getSortMode().acceptTraveller((NetworkTileSortingMachineBase) getNetworkTile(), traveller, from);
        if (remaining == null)
            return false;
        if (remaining.isEmpty())
            return true;

        traveller.setStack(remaining);
        return false;
    }
}