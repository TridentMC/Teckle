package com.tridevmc.teckle.api;

import com.mojang.serialization.MapCodec;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkNode;
import net.minecraft.core.Direction;

/**
 * Decides which nodes a traveller is allowed to go to, gets saved with the traveller.
 */
public interface INodeSelector {

    /**
     * Check if the traveller can go to the given node.
     *
     * @param node the node to check.
     * @param side the side of the node the traveller would enter from.
     * @return true if the node can be used, false otherwise.
     */
    boolean canSelect(WorldNetworkNode node, Direction side);

    /**
     * Get the codec used to save this selector, needs to be registered in NodeSelectors.
     */
    MapCodec<? extends INodeSelector> getCodec();
}