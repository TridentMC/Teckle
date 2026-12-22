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

package com.tridevmc.teckle.common.worldnetwork.common;

import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkEndpoint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Stands in for the end of a path on the client.
 */
public class DummyWorldNetworkEndpoint extends WorldNetworkEndpoint {
    public DummyWorldNetworkEndpoint(IWorldNetwork network, BlockPos position) {
        super(network, position, null);
    }

    @Override
    public boolean inject(WorldNetworkTraveller traveller, Direction from) {
        return false;
    }
}