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

import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public abstract class WorldNetworkEndpoint extends WorldNetworkNode {

    public WorldNetworkEndpoint(IWorldNetwork network, BlockPos position, Direction capabilityFace) {
        super(network, position, capabilityFace);
    }

    /**
     * Inject a traveller into an endpoint. It becomes the responsibility of the endpoint to remove the traveller
     * from the network.
     *
     * @param traveller the traveller being injected.
     * @return true if the traveller was successfully injected, false otherwise.
     */
    public abstract boolean inject(WorldNetworkTraveller traveller, Direction from);
}