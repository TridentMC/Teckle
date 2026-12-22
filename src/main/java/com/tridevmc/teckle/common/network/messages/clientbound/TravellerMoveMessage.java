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

package com.tridevmc.teckle.common.network.messages.clientbound;

import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.teckle.client.worldnetwork.ClientTravellerManager;
import com.tridevmc.teckle.common.network.messages.TeckleMessage;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import com.tridevmc.teckle.common.worldnetwork.common.pathing.WorldNetworkPath;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;

import javax.annotation.Nullable;

/**
 * Handles changes in a travellers path on the client.
 */
@RegisteredMessage(channel = "network", destination = LogicalSide.CLIENT)
public class TravellerMoveMessage extends TeckleMessage {

    public int pathIndex = -1;
    public CompoundTag data;
    public WorldNetworkPath path;

    public TravellerMoveMessage() {
    }

    public TravellerMoveMessage(WorldNetworkTraveller traveller) {
        this.path = traveller.activePath;
        this.pathIndex = this.path.getIndex() - 1;
        this.data = traveller.data;
    }

    @Override
    public void handle(@Nullable Player player) {
        ClientTravellerManager.move(data, path, pathIndex);
    }
}