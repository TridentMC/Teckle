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

package com.tridevmc.teckle.common.worldnetwork.common.node;

import com.tridevmc.teckle.api.INodeSelector;
import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.api.capabilities.WorldNetworkTile;
import com.tridevmc.teckle.common.network.messages.clientbound.TravellerDataMessage;
import com.tridevmc.teckle.common.worldnetwork.common.NodeSelectors;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;

/**
 * A node used to add travellers to a network, handles initial endpoint finding, as well as finding new endpoints when one fails.
 */
public class WorldNetworkEntryPoint extends WorldNetworkNode {

    private final WorldNetworkEndpoint endpoint = new WorldNetworkEndpoint(getNetwork(), getPosition(), getCapabilityFace()) {
        @Override
        public boolean inject(WorldNetworkTraveller traveller, Direction from) {
            WorldNetworkTile networkTile = WorldNetworkEntryPoint.this.getNetworkTile();
            networkTile.acceptReturn(traveller, from);
            return true;
        }
    };
    private Direction outputFace = Direction.DOWN;

    public WorldNetworkEntryPoint(IWorldNetwork network, BlockPos position, Direction capabilityFace, Direction outputFace) {
        this.setNetwork(network);
        this.setPosition(position);
        this.setCapabilityFace(capabilityFace);
        this.setOutputFace(outputFace);
        this.getEndpoint().setPosition(this.getPosition());
        this.getEndpoint().setNetwork(this.getNetwork());
    }

    @Override
    public void setNetwork(IWorldNetwork network) {
        super.setNetwork(network);
        if (endpoint != null)
            endpoint.setNetwork(network);
    }

    public WorldNetworkTraveller addTraveller(CompoundTag data, boolean send) {
        return addTraveller(data, send, NodeSelectors.ANY);
    }

    public WorldNetworkTraveller addTraveller(CompoundTag data, boolean send, INodeSelector nodeSelector) {
        WorldNetworkTraveller traveller = new WorldNetworkTraveller(this, data);
        traveller.setNodeSelector(nodeSelector);

        if (traveller.genInitialPath(this)) {
            getNetwork().registerTraveller(traveller, false);
            if (send) {
                new TravellerDataMessage(TravellerDataMessage.Action.REGISTER, traveller, true).sendToAllWatching(getNetwork().getLevel(), getPosition());
            }
            return traveller;
        }

        return WorldNetworkTraveller.NONE;
    }

    public Direction getOutputFace() {
        return outputFace;
    }

    public void setOutputFace(Direction outputFace) {
        this.outputFace = outputFace;
    }

    public WorldNetworkEndpoint getEndpoint() {
        return endpoint;
    }
}