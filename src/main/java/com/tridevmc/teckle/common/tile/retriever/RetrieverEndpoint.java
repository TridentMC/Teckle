package com.tridevmc.teckle.common.tile.retriever;

import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkEndpoint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

public class RetrieverEndpoint extends WorldNetworkEndpoint {
    public RetrieverEndpoint(IWorldNetwork network, BlockPos position, Direction capabilityFace) {
        super(network, position, capabilityFace);
    }

    @Override
    public boolean inject(WorldNetworkTraveller traveller, Direction from) {
        NetworkTileRetrieverInput retriever = (NetworkTileRetrieverInput) this.getNetworkTile();
        if (retriever == null)
            return false;

        ItemStack remaining = retriever.acceptTraveller(traveller);
        if (remaining == null)
            return false;
        if (remaining.isEmpty())
            return true;

        traveller.setStack(remaining);
        return false;
    }
}