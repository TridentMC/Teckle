package com.tridevmc.teckle.common.tile.networktiles;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Behaves the same as a transposer on the network, registered separately so it's saved as a breaker.
 */
public class NetworkTileBreaker extends NetworkTileTransposer {

    public NetworkTileBreaker(Level level, BlockPos pos, Direction face) {
        super(level, pos, face);
    }
}