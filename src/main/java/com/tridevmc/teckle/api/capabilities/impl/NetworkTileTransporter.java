/*
 *    Copyright 2017 Benjamin K (darkevilmac)
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */

package com.tridevmc.teckle.api.capabilities.impl;

import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.api.capabilities.WorldNetworkTile;
import com.tridevmc.teckle.common.TeckleLog;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * A simple network tile that only creates a node of the given class, used for things that just move travellers.
 */
public abstract class NetworkTileTransporter extends WorldNetworkTile {
    public Class<? extends WorldNetworkNode> nodeClazz;

    public NetworkTileTransporter(Level level, BlockPos pos, Direction face, Class<? extends WorldNetworkNode> nodeClazz) {
        super(level, pos, face);
        this.nodeClazz = nodeClazz;
    }

    @Override
    public WorldNetworkNode createNode(IWorldNetwork network, BlockPos pos) {
        try {
            return nodeClazz.getConstructor(IWorldNetwork.class, BlockPos.class, Direction.class).newInstance(network, pos, getCapabilityFace());
        } catch (ReflectiveOperationException e) {
            TeckleLog.error("Failed to instantiate a WorldNetworkNode for class {}", nodeClazz, e);
        }

        return null;
    }
}